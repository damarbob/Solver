package id.my.dsm.vrpsolver.optimization;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import id.my.dsm.vrpsolver.model.Location;
import id.my.dsm.vrpsolver.model.MatrixElement;
import id.my.dsm.vrpsolver.logging.Logger;
import id.my.dsm.vrpsolver.model.Solution;
import id.my.dsm.vrpsolver.model.Vehicle;

public class NearestNeighborOptimizer implements Optimizer {

    private static final String TAG = NearestNeighborOptimizer.class.getSimpleName();

    private final Logger logger;

    public NearestNeighborOptimizer(Logger logger) {
        this.logger = logger;
    }

    @Override
    public List<Solution> optimize(List<MatrixElement> matrix, List<Location> places, List<Vehicle> vehicles, int depotPlaceIndex, boolean isRoundTrip) {
        return computeCapacitatedNearestNeighborResult(matrix, places, vehicles, depotPlaceIndex, isRoundTrip);
    }

    public List<Solution> computeCapacitatedNearestNeighborResult(List<MatrixElement> distancesArray, @NonNull List<Location> places, @NonNull List<Vehicle> vehicles, int depotPlaceIndex, boolean isRoundTrip) {

        logger.d(TAG, "computeCapacitatedNearestNeighborResult: Start of NN method");
        logger.d(TAG, "computeCapacitatedNearestNeighborResult: Distances: " + distancesArray.size() + " | Places: " + places.size() + " | Vehicles: " + Vehicle.Toolbox.getDefaultVehicle(vehicles));

        ArrayList<Solution> solutions = new ArrayList<>(); // Store the Nearest Neighbor produced distance or the final result

        // Get the default vehicle
        Vehicle vehicle = Vehicle.Toolbox.getDefaultVehicle(vehicles);
        vehicle = vehicle != null ? vehicle : vehicles.get(0);

        // Used places needs to be stored inside arraylist to check whether the distance that is about to calculate is already used or not
        ArrayList<Location> usedPlaces = new ArrayList<>();
        Location depotPlace = places.get(depotPlaceIndex); // Set the depot place by place index  TODO: Change to placeID
        usedPlaces.add(depotPlace);

        // Sort vehicles, move default vehicle to the first
        ArrayList<Vehicle> sortedVehicles = new ArrayList<>(vehicles);
        sortedVehicles.remove(vehicle);
        sortedVehicles.add(0, vehicle);

        // Clone vehicles for each dispatch limit
        ArrayList<Vehicle> fleet = new ArrayList<>();
        for (Vehicle v : sortedVehicles)
            if (v.getDispatchLimit() > 0)
                for (int i = 0; i < v.getDispatchLimit(); i ++) {
                    fleet.add(v);
                }

        boolean startNewRoute = false;

        for (Vehicle v : fleet) {

            // Skip current vehicle if solutions
            if (usedPlaces.containsAll(places))
                continue;

            ////

            // Vehicle remaining capacity should be visible in the entire scope for use multiple times
            double vehicleRemainingCapacity = v.getCapacity();

            // Compute solution for single trip
            ArrayList<Solution> trip = new ArrayList<>(); // Store the Nearest Neighbor produced distance or the final result

            for (int j = 0; vehicleRemainingCapacity >= 0; j++) {

                if (startNewRoute)
                    usedPlaces.add(depotPlace);

                // Filter the distancesArray by the last place used so that it will show the distance only FROM that place to ANY place because isOrigin is true.
                List<MatrixElement> filteredMatrixElements = id.my.dsm.vrpsolver.utils.MatrixUtils.filterDistancesArrayByPlace(distancesArray, usedPlaces.get(usedPlaces.size() - 1), true);
                if (startNewRoute) {
                    usedPlaces.remove(depotPlace);
                    startNewRoute = false;
                }

                List<MatrixElement> processedMatrixElements = id.my.dsm.vrpsolver.utils.MatrixUtils.filterDistancesArrayByPlaces(filteredMatrixElements, usedPlaces, true, false);

                List<MatrixElement> sufficientCapacityMatrixElements = id.my.dsm.vrpsolver.utils.MatrixUtils.filterDistancesArrayBySufficientCapacity(processedMatrixElements, vehicleRemainingCapacity);

                if (sufficientCapacityMatrixElements.size() == 0) {

                    if (!isRoundTrip)
                        break;

                    // Find a distance that go straight to depot and add to solutions (ROUNDTRIP)
                    for (MatrixElement matrixElement : filteredMatrixElements) {

                        if (matrixElement.getDestination().equals(depotPlace) && trip.size() > 0 && matrixElement.getOrigin().equals(trip.get(trip.size() - 1).getDestination())) {
                            Solution solution = Solution.fromMatrixElement(matrixElement);
                            solution.setCarry(vehicleRemainingCapacity);
                            solution.setVehicleId(v.getId()); // Assign vehicle id to solutionDistance
                            trip.add(solution);
                            startNewRoute = true;
//                            Log.d(TAG, "computeCapacitatedNearestNeighborResult: Last used places: " + usedPlaces.get(usedPlaces.size()-1).getName());
//                            Log.d(TAG, "computeCapacitatedNearestNeighborResult: (ROUNDTRIP) Added matrixElement " + solution.getOrigin().getName() + " to " + solution.getDestination().getName() + ": " + solution.getDistance());

                        }
                    }

                    break;

                }

                List<MatrixElement> bestMatrixElements = id.my.dsm.vrpsolver.utils.MatrixUtils.findBestDistances(sufficientCapacityMatrixElements);
                Solution bestDistance = Solution.fromMatrixElement(bestMatrixElements.get(0));

                double demands = bestDistance.getDestination().getDemands();
                vehicleRemainingCapacity -= demands;

                bestDistance.setDemand(demands);
                bestDistance.setCarry(vehicleRemainingCapacity);
                bestDistance.setVehicleId(v.getId()); // Assign vehicle id to solutionDistance

                usedPlaces.add(bestDistance.getDestination());
                trip.add(bestDistance);
//                Log.e(TAG, "(NN): Added distance " + bestDistance.getOrigin().getName() + " to " + bestDistance.getDestination().getName() + ": " + bestDistance.getDistance());

            }

            solutions.addAll(trip);


        }

        return solutions;
    }
}
