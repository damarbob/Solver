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

public class SavingMatrixOptimizer implements Optimizer {

    private static final String TAG = SavingMatrixOptimizer.class.getSimpleName();

    private final Logger logger;
    private final Optimizer nearestNeighborOptimizer;

    public SavingMatrixOptimizer(Logger logger) {
        this.logger = logger;
        this.nearestNeighborOptimizer = new NearestNeighborOptimizer(logger);
    }

    @Override
    public List<Solution> optimize(List<MatrixElement> matrix, List<Location> places, List<Vehicle> vehicles, int depotPlaceIndex, boolean isRoundTrip) {
        return computeCapacitatedSavingMatrixResult(matrix, places, vehicles, depotPlaceIndex, isRoundTrip);
    }

    public List<Solution> computeCapacitatedSavingMatrixResult(List<MatrixElement> distancesArray, @NonNull List<Location> places, @NonNull List<Vehicle> vehicles, int depotPlaceIndex, boolean isRoundTrip) {

        // Result distances
        ArrayList<Solution> solutions = new ArrayList<>();

        // Filter distances to only those that has a savingDistance
        Location depot = Location.Toolbox.getByProfile(places, Location.Profile.SOURCE).get(0);
        ArrayList<MatrixElement> savingMatrixElements = new ArrayList<>();

        for (MatrixElement matrixElement : distancesArray) {

            if (matrixElement.getSavingDistance() == 0 && (matrixElement.getOrigin().equals(depot) || matrixElement.getDestination().equals(depot)))
                continue;

            // Validate whether the matrixElement is already exists
            boolean isExists = false;

            for (MatrixElement d : savingMatrixElements) {

                // Looking for the reversed matrixElement
                if (matrixElement.getOrigin().equals(d.getDestination()) && matrixElement.getDestination().equals(d.getOrigin())) {
                    isExists = true;
                    break; // Break loop if matrixElement is exists
                }

            }

            if (!isExists)
                savingMatrixElements.add(matrixElement);

        }

        // Log saving distances
//        for (MatrixElement d : savingMatrixElements) {
//            Log.e(TAG + "(SM)", "MatrixElement with saving: MatrixElement " + d.getOrigin().getName() + " to " + d.getDestination().getName());
//        }

        // Begin computation
        ArrayList<MatrixElement> maxMatrixElements = new ArrayList<>();
        int totalDest = Location.Toolbox.getByProfile(places, Location.Profile.DESTINATION).size();
        int iteration = ((totalDest * totalDest) - totalDest) / 2; // Number of iteration self defined formula

        logger.e(TAG + "(SM)", "Iteration: " + iteration + " | Saving distances: " + savingMatrixElements.size());

        // Sort saving distances descending
        for (int i = 0; i < iteration; i++) {

            MatrixElement maxMatrixElement = savingMatrixElements.get(0);

            // Find the largest saving value
            for (int j = 0; j < savingMatrixElements.size(); j++) {

                MatrixElement matrixElement = savingMatrixElements.get(j);

                // If matrixElement is larger than current maxMatrixElement
                if (matrixElement.getSavingDistance() > maxMatrixElement.getSavingDistance()) {
                    maxMatrixElement = matrixElement;
                }

            }

            savingMatrixElements.remove(maxMatrixElement);

            maxMatrixElements.add(maxMatrixElement); // Add the largest distance into array

            // Log largest distance
//            Log.e(TAG + "(SM)", "Descending sorted distance: " + maxMatrixElement.getSavingDistance() + " | Origin: " + maxMatrixElement.getOrigin().getName() + " | Destination: " + maxMatrixElement.getDestination().getName());

        }

        // Main iteration
        ArrayList<ArrayList<Location>> placeGroups = new ArrayList<>();
        ArrayList<Location> usedPlaces = new ArrayList<>();

        Vehicle vehicle = Vehicle.Toolbox.getDefaultVehicle(vehicles);
        if (vehicle == null)
            vehicle = vehicles.get(0);

        // Sort vehicles, move default vehicle to the first
        ArrayList<Vehicle> sortedVehicles = new ArrayList<>(vehicles);
        sortedVehicles.remove(vehicle);
        sortedVehicles.add(0, vehicle);

        // Clone vehicles for each dispatch limit
        logger.e(TAG + "(SM)", "Start populating vehicles...");
        ArrayList<Vehicle> dispatchableVehicles = new ArrayList<>();
        for (Vehicle v : sortedVehicles)
            if (v.getDispatchLimit() > 0)
                for (int i = 0; i < v.getDispatchLimit(); i ++) {
                    dispatchableVehicles.add(v);
                }

        // Log dispatchableVehicles content
        for (Vehicle v : dispatchableVehicles)
            logger.e(TAG, "Vehicle added:" + v.getId());

        boolean forceStopComputation = false;

        for (MatrixElement matrixElement : maxMatrixElements) {

            double vehicleCapacity;

            Location origin = matrixElement.getOrigin();
            Location destination = matrixElement.getDestination();

            boolean isOriginExists = usedPlaces.contains(origin);
            boolean isDestinationExists = usedPlaces.contains(destination);

//            logger.e(TAG + "(SM)", "Inspecting MatrixElement " + matrixElement.getSavingDistance() + " | Origin: " + matrixElement.getOrigin().getName() + " | Destination: " + matrixElement.getDestination().getName());

            if (isOriginExists && isDestinationExists) {
                logger.e(TAG + "(SM)", "MatrixElement " + matrixElement.getSavingDistance() + ": Skipped due to both of its contents has been used");
                continue;
            }

            // Initialize container to list places that has grouped and existed in a placeGroup in the next loop
            ArrayList<Location> groupedPlaces = new ArrayList<>();

            /*
                Loops through places group if any.
                Useful if the iterated matrixElement's places whether origin or destination
                is a part of an existing placeGroup.
                If no placeGroup existed, skip immediately by the nature of foreach loop
                itself.
             */
            for (ArrayList<Location> placeGroup : placeGroups) {

                int i = placeGroups.indexOf(placeGroup);

                if (i > dispatchableVehicles.size() - 1) {
                    forceStopComputation = true;
                    continue;
                }

                vehicleCapacity = dispatchableVehicles.get(i).getCapacity();  // Get vehicle capacity from the matching index

                logger.e(TAG + "(SM)", "Inspecting placeGroup " + i + " from MatrixElement " + matrixElement.getSavingDistance() + " | Using vehicle: " + dispatchableVehicles.get(i).getId());

                groupedPlaces.addAll(placeGroup); // List places inside placeGroup into groupedPlaces for use outside of the loop

                // Check to see if whether the origin or destination existed in the current placeGroup
                boolean isOriginExistsInPlaceGroup = placeGroup.contains(origin);
                boolean isDestinationExistsInPlaceGroup = placeGroup.contains(destination);

//                if (isOriginExistsInPlaceGroup)
//                    Log.e(TAG + "(SM)", "Origin exists in placeGroup " + i);
//
//                if (isDestinationExistsInPlaceGroup)
//                    logger.e(TAG + "(SM)", "Destination exists in placeGroup " + i);

                // Immediately skip if both origin and destination exist in the current placeGroup
                if (isOriginExistsInPlaceGroup && isDestinationExistsInPlaceGroup) {
                    logger.e(TAG + "(SM)", "Both origin and destination exist in the placeGroup " + i);
                    break;
                }

                // Sum all demands of the place group
                double totalDemand = 0;
                for (Location p : placeGroup)
                    totalDemand += p.getDemands();

                // Check whether the demand of origin or destination and current placeGroup fits the vehicleCapacity
                boolean isOriginCapacityFitsInPlaceGroup = totalDemand + origin.getDemands() <= vehicleCapacity;
                boolean isDestinationCapacityFitsInPlaceGroup = totalDemand + destination.getDemands() <= vehicleCapacity;

//                if (isOriginCapacityFitsInPlaceGroup)
//                    Log.e(TAG + "(SM)", "Origin capacity fits in placeGroup " + i);
//
//                if (isDestinationCapacityFitsInPlaceGroup)
//                    logger.e(TAG + "(SM)", "Destination capacity fits in placeGroup " + i);

                logger.e(TAG + "(SM)", "Total demands of placeGroup " + i + ": " + totalDemand);

                if (isOriginExistsInPlaceGroup && isDestinationCapacityFitsInPlaceGroup) {
                    placeGroup.add(destination);
//                    Log.e(TAG + "(SM)", "Added " + destination.getName() + " (destination) into placeGroup(" + placeGroups.indexOf(placeGroup) + ") from MatrixElement " + matrixElement.getSavingDistance());
                    usedPlaces.add(destination);
                } else if (isDestinationExistsInPlaceGroup && isOriginCapacityFitsInPlaceGroup) {
                    placeGroup.add(origin);
//                    Log.e(TAG + "(SM)", "Added " + origin.getName() + " (origin) into placeGroup(" + placeGroups.indexOf(placeGroup) + ") from MatrixElement " + matrixElement.getSavingDistance());
                    usedPlaces.add(origin);
                }

            }

            // If the placeGroups size is equal or more than dispatchableVehicles size, prevent creation of a new placeGroup
            if (placeGroups.size() - 1 >= dispatchableVehicles.size() - 1) {
                forceStopComputation = true; // By enabling the force stop computation, prevents unused places from being added to the solution
                continue; // Must use continue to finish the inspection to all distances
            }

            // Checks if both origin & destination capacity fits
            vehicleCapacity = dispatchableVehicles.get(placeGroups.size() == 0 ? 0 : placeGroups.size() - 1).getCapacity(); // Get vehicle capacity from the matching index
            boolean isDistanceCapacityFits = origin.getDemands() + destination.getDemands() <= vehicleCapacity;

            // Checks origin and destination presence in the existing groupedPlaces
            boolean isOriginExistsInGroupedPlaces = groupedPlaces.contains(origin);
            boolean isDestinationExistsInGroupedPlaces = groupedPlaces.contains(destination);

            // Insert both origin and destination for the first loop or if the origin & destination don't exist in the groupedPlaces, AND if the capacity fits
            ArrayList<Location> ap = new ArrayList<>();
            if (
                    (placeGroups.size() == 0 || (!isOriginExistsInGroupedPlaces && !isDestinationExistsInGroupedPlaces))
                            && isDistanceCapacityFits
            ) {

                ap.add(origin);
                ap.add(destination);

                placeGroups.add(ap);
                usedPlaces.addAll(ap);

//                Log.e(TAG + "(SM)", "Added " + origin.getName() + " and " + destination.getName() + " into a NEW placeGroup(" + placeGroups.indexOf(ap) + ") from MatrixElement " + matrixElement.getSavingDistance());
            }

        }

        logger.e(TAG + "(SM)", "Begin populating used places");

//        for (DSMPlace p : usedPlaces)
//            logger.e(TAG + "(SM)", "Used: " + p.getName());

        // Populate unused places into one array if computation doesn't force stopped
        if (!forceStopComputation) {
            ArrayList<Location> unusedPlaces = new ArrayList<>();
            for (Location p : places) {
                if (!usedPlaces.contains(p) && !p.equals(depot)) {
                    unusedPlaces.add(p);
//                    Log.e(TAG + "(SM)", "Unused: " + p.getName());
                }
            }

            // Add unusedPlaces into placesGroup
            if (unusedPlaces.size() > 0) {
                /*
                    Possibilities on unusedPlaces:
                    - Filled with leftover places that have don't have pair due to large amount of demands
                 */
                for (Location p : unusedPlaces)
                    placeGroups.add(new ArrayList<>(Collections.singletonList(p)));

                // Warn if the number of unusedPlaces is more than 1 because there might be an error in the algorithm
                if (unusedPlaces.size() > 2)
                    logger.e(TAG + "(SM)", "Unused place should be a maximum of one. The solution produce more than one unused places. There might be an error during optimization!");
            }
        }

        logger.e(TAG + "(SM)", "Start of placeGroups log session");

        for (int i = 0; i < placeGroups.size(); i++) {
            ArrayList<Location> ap = placeGroups.get(i);

            ap.add(0, depot); // Adds depot every placeGroup's end

            logger.e(TAG + "(SM)", "Start of placeGroup " + i + " contents");

//            for (DSMPlace p : ap) {
//                logger.e(TAG + "(SM)", "placeGroup " + i + " content: " + p.getName());
//            }

            /*
                Filter all distances from distancesArray which its origin and destination are members of
                the current placeGroup. Required before continuing to optimization.
             */
            List<MatrixElement> filteredMatrixElements = id.my.dsm.vrpsolver.utils.MatrixUtils.filterDistancesArrayByPlacesStrict(distancesArray, ap);

            ArrayList<Vehicle> assignedVehicle = new ArrayList<>(Collections.singletonList(dispatchableVehicles.get(i)));

            List<Solution> optimizedDistances = nearestNeighborOptimizer.optimize(filteredMatrixElements, ap, assignedVehicle, 0, isRoundTrip);
            solutions.addAll(optimizedDistances);

            logger.e(TAG + "(SM)", "Start of placeGroup " + i + " optimized distances");
//            for (Solution s : optimizedDistances) {
//                logger.e(TAG + "(SM)", "placeGroup " + i + ": Place:" + s.getOrigin().getName() + " | Place: " + s.getDestination().getName());
//            }

            logger.e(TAG + "(SM)", "Start of placeGroup " + i + " demands");

            double totalDemands = 0;
//            for (DSMPlace p : ap) {
//                totalDemands += p.getDemands();
//                logger.e(TAG + "(SM)", "placeGroup " + i + ": " + p.getName() + ", demands: " + totalDemands);
//            }

            logger.e(TAG + "(SM)", "Total demands: " + totalDemands);
            logger.e(TAG + "(SM)", "End of placeGroup " + i);

        }

        return solutions;

    }

}
