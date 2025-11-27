package id.my.dsm.vrpsolver;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import id.my.dsm.vrpsolver.enums.OptimizationMethod;
import id.my.dsm.vrpsolver.event.OptimizationResponseError;
import id.my.dsm.vrpsolver.event.OptimizationResponseListener;
import id.my.dsm.vrpsolver.model.Location;
import id.my.dsm.vrpsolver.model.MatrixElement;
import id.my.dsm.vrpsolver.model.Solution;
import id.my.dsm.vrpsolver.model.Vehicle;
import id.my.dsm.vrpsolver.optimization.NearestNeighborOptimizer;
import id.my.dsm.vrpsolver.optimization.Optimizer;
import id.my.dsm.vrpsolver.optimization.SavingMatrixOptimizer;
import id.my.dsm.vrpsolver.logging.Logger;
import id.my.dsm.vrpsolver.utils.MatrixUtils;

public class DSMSolver {

    // Constants
    private static final String TAG = DSMSolver.class.getSimpleName();

    // Internal dependencies
    private Optimizer optimizer;
    private Logger logger;

    public DSMSolver(Optimizer optimizer) {
        this.optimizer = optimizer;
    }

    public void setLogger(Logger logger) {
        this.logger = logger;
    }

    /**
     * Optimization builder for DSMSolver, recommended to be invoked under background thread
     */
    public class OptimizationBuilder {

        private final List<MatrixElement> matrix;
        private final List<Location> places;
        private final List<Vehicle> vehicles;
        private boolean isRoundTrip = true;

        public OptimizationBuilder(
                @NonNull List<MatrixElement> matrix,
                @NonNull List<Location> places,
                @NonNull List<Vehicle> vehicles
        ) {
            this.matrix = matrix;
            this.places = places;
            this.vehicles = vehicles;
        }

        public OptimizationBuilder withRoundTrip(boolean isRoundTrip) {
            this.isRoundTrip = isRoundTrip;
            return this;
        }

        public void optimize() {

            if (optimizer == null) {
                sendOptimizationFailedResponse(OptimizationResponseError.METHOD_NOT_IMPLEMENTED);
                return;
            }

            // Pick the first source because NN & SM only accepts one source
            Location source = Location.Toolbox.getByProfile(places, Location.Profile.SOURCE).get(0);
            int depotPlaceIndex = places.indexOf(source);

            sendOptimizationSuccessResponse(optimizer.optimize(matrix, places, vehicles, depotPlaceIndex, isRoundTrip));

        }

    }

    private final List<OptimizationResponseListener> optimizationResponseListeners = new ArrayList<>();
    public void setOnOptimizationResponseListener(OptimizationResponseListener listener) {
        optimizationResponseListeners.add(listener);
    }
    private void sendOptimizationSuccessResponse(List<Solution> solutions) {
        for (OptimizationResponseListener listener :  optimizationResponseListeners) {
            if (listener != null)
                listener.onOptimizationSuccess(solutions);
            else
                optimizationResponseListeners.remove(listener);
        }
    }
    private void sendOptimizationFailedResponse(OptimizationResponseError error) {
        for (OptimizationResponseListener listener :  optimizationResponseListeners) {
            if (listener != null)
                listener.onOptimizationFailed(error);
            else
                optimizationResponseListeners.remove(listener);
        }
    }


}
