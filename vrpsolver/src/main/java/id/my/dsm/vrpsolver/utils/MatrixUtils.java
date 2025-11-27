package id.my.dsm.vrpsolver.utils;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import id.my.dsm.vrpsolver.model.Location;
import id.my.dsm.vrpsolver.model.MatrixElement;
import id.my.dsm.vrpsolver.logging.Logger;
import id.my.dsm.vrpsolver.model.Solution;
import id.my.dsm.vrpsolver.model.Vehicle;

public class MatrixUtils {

    private static final String TAG = MatrixUtils.class.getSimpleName();
    private static Logger logger;

    public static void setLogger(Logger logger) {
        MatrixUtils.logger = logger;
    }

    public static ArrayList<MatrixElement> getDistanceFromPlaceSequence(ArrayList<Location> places, ArrayList<Double> distanceValues, ArrayList<Double> durationValues) {

        ArrayList<MatrixElement> matrixElements = new ArrayList<>(); // To keep the result in memory

        boolean isRoundTrip;

        if (places.size() == distanceValues.size() || places.size() == durationValues.size())
            isRoundTrip = true;
        else if (places.size() == distanceValues.size() - 1 || places.size() == durationValues.size() - 1)
            isRoundTrip = false;
        else
            return matrixElements;

        for (int i = 0; i < places.size() - 1; i++) {

            Location p = places.get(i);
            Location p2 = places.get(i + 1);

            MatrixElement d = new MatrixElement(p, p2, distanceValues.get(i));

            if (durationValues != null && durationValues.size() > 0)
                d.setDuration(durationValues.get(i));

            matrixElements.add(d);

        }

        if (isRoundTrip) {
            // Assume the depot is the first place
            MatrixElement d = new MatrixElement(places.get(places.size() - 1), places.get(0), distanceValues.get(distanceValues.size() - 1));

            if (durationValues != null && durationValues.size() > 0)
                d.setDuration(durationValues.get(durationValues.size() - 1));

            matrixElements.add(d);

        }

        return matrixElements;
    }

    // DEPENDENCIES FUNCTIONALITY

    // TODO: Finish thoroughly
    public static void calculateDistanceSavingValue(@NonNull List<Location> places, List<MatrixElement> distancesArray) {

        // Pick the first source because Saving Matrix method only accepts one source
        Location source = Location.Toolbox.getByProfile(places, Location.Profile.SOURCE).get(0);
        int depotId = places.indexOf(source);

        // Saving MatrixElement (Saving matrix equivalent) TODO: Extract depotId as a parameter
        for (MatrixElement matrixElement : distancesArray) {

            int oriId = places.indexOf(matrixElement.getOrigin());
            int destId = places.indexOf(matrixElement.getDestination());

            if (oriId == depotId || destId == depotId) {
                continue;
            }

            double doi = 0;
            double doj = 0;
            double dij = 0;

            for (MatrixElement matrixElement2 : distancesArray) {
                if (places.indexOf(matrixElement2.getOrigin()) == depotId && places.indexOf(matrixElement2.getDestination()) == oriId) {
                    doi = matrixElement2.getDistance();
                } else if (places.indexOf(matrixElement2.getOrigin()) == depotId && places.indexOf(matrixElement2.getDestination()) == destId) {
                    doj = matrixElement2.getDistance();
                } else if (places.indexOf(matrixElement2.getOrigin()) == oriId && places.indexOf(matrixElement2.getDestination()) == destId) {
                    dij = matrixElement2.getDistance();
                }
            }

            double sij = doi + doj - dij;

            if (logger != null) {
                logger.d(TAG, "MatrixElement saving: " + doi + " + " + doj + " - " + dij + " = " + sij);
            }

//            if (sij > 0)
            matrixElement.setSavingDistance(sij);

        }

    }

    /***
     * Filter a list of distances by a place. Must be called after populateEstimatedDistancesArray.
     *
     * @param distancesArray Arraylist of distances
     * @param place Place object by which the distances filtered
     * @return An arraylist of distance
     */
    public static List<MatrixElement> filterDistancesArrayByPlace(@NonNull List<MatrixElement> distancesArray, Location place, boolean isOrigin) {
        ArrayList<MatrixElement> filteredDistancesArray = new ArrayList<>();

        for (MatrixElement matrixElement : distancesArray) {
            if (isOrigin && matrixElement.getOrigin().equals(place)) {
                filteredDistancesArray.add(matrixElement);
            }
            if (!isOrigin && matrixElement.getDestination().equals(place)) {
                filteredDistancesArray.add(matrixElement);
            }
        }

        return filteredDistancesArray;
    }

    /***
     * Filter the distances by an arraylist of "used places". Any distances object that contains one of "used places" array will not be returned. Therefore, reduces redundancy.
     *
     * @param distancesArray An arraylist of distances
     * @param places An arraylist of places
     * @return Arraylist of distances filtered by places
     */
    public static List<MatrixElement> filterDistancesArrayByPlaces(List<MatrixElement> distancesArray, List<Location> places, boolean excludeLastPlace, boolean filterIn) {
        ArrayList<MatrixElement> filteredDistancesArrayByPlaces = new ArrayList<>();
        ArrayList<Location> usedPlacesModified = new ArrayList<>(places);

        if (excludeLastPlace) {
            usedPlacesModified.remove(usedPlacesModified.size() - 1);
        }

        for (MatrixElement matrixElement : distancesArray) {
            boolean acceptedDistance = !filterIn ? !usedPlacesModified.contains(matrixElement.getOrigin()) && !usedPlacesModified.contains(matrixElement.getDestination()) : usedPlacesModified.contains(matrixElement.getOrigin()) || usedPlacesModified.contains(matrixElement.getDestination());

            if (acceptedDistance) {
                filteredDistancesArrayByPlaces.add(matrixElement);
            }
        }

        return filteredDistancesArrayByPlaces;
    }

    public static List<MatrixElement> filterDistancesArrayByPlacesStrict(List<MatrixElement> distancesArray, List<Location> places) {
        ArrayList<MatrixElement> filteredDistancesArrayByPlaces = new ArrayList<>();

        for (MatrixElement matrixElement : distancesArray) {
            boolean acceptedDistance = places.contains(matrixElement.getOrigin()) && places.contains(matrixElement.getDestination());

            if (acceptedDistance) {
                filteredDistancesArrayByPlaces.add(matrixElement);
            }
        }

        return filteredDistancesArrayByPlaces;

    }

    public static List<MatrixElement> filterDistancesArrayBySufficientCapacity(@NonNull List<MatrixElement> distancesArray, double vehicleCapacity) {
        ArrayList<MatrixElement> sufficientCapacityMatrixElements = new ArrayList<>();

        for (MatrixElement matrixElement : distancesArray) {

            if ((vehicleCapacity - matrixElement.getDestination().getDemands()) >= 0) {
                sufficientCapacityMatrixElements.add(matrixElement);
            }

        }

        return sufficientCapacityMatrixElements;
    }

    /***
     * Find the best (minimum) matrixElements among a list of matrixElements. Best in combination with filterDistance.
     *
     * @param matrixElements An arraylist of matrixElements
     * @return An arraylist of matrixElements object that contain the minimum distance value
     */
    public static List<MatrixElement> findBestDistances(@NonNull List<MatrixElement> matrixElements) {
        ArrayList<MatrixElement> bestMatrixElements = new ArrayList<>();
        ArrayList<Double> distanceValue = new ArrayList<>();

        // Assign distance value into distanceValue
        for (MatrixElement matrixElement : matrixElements) {
            distanceValue.add(matrixElement.getDistance());
        }

        // Get the best distance value
        int bestId = distanceValue.indexOf(Collections.min(distanceValue));
        double bestDistanceValue = distanceValue.get(bestId);

        // Check each value of matrixElements for the min and store it into bestMatrixElements array
        for (MatrixElement matrixElement : matrixElements) {

            // Find matrixElements with the most minimum value
            if (matrixElement.getDistance() == bestDistanceValue) {
                bestMatrixElements.add(matrixElement);
            }
        }

        return bestMatrixElements;
    }

    @NonNull
    public static List<MatrixElement> symmetrizeMatrix(@NonNull List<MatrixElement> matrix) {

        ArrayList<MatrixElement> resultMatrix = new ArrayList<>(matrix);

        for (MatrixElement d : resultMatrix) {

            Location origin = d.getOrigin();
            Location destination = d.getDestination();
            double distance = d.getDistance();

            // Iterate through matrix again and find the opposite distance and set the value to match the previous distance
            for (MatrixElement d2 : resultMatrix)
                if (d2.getOrigin().equals(destination) && d2.getDestination().equals(origin)) // If it's opposite distance
                    d2.setDistance(distance);

        }

        return resultMatrix;

    }

    @NonNull
    private static ArrayList<MatrixElement> adaptPlacesToDistances(ArrayList<MatrixElement> distancesArray, ArrayList<Location> places) {

        ArrayList<MatrixElement> matrixElements = new ArrayList<>(); // To keep the result in memory

        for (int i = 0; i < places.size() - 1; i++) {
            Location p = places.get(i);
            Location p2 = places.get(i + 1);

            for (MatrixElement d : distancesArray) {

                if (d.getOrigin().equals(p) && d.getDestination().equals(p2))
                    matrixElements.add(d);

            }

        }

        return matrixElements;
    }

}
