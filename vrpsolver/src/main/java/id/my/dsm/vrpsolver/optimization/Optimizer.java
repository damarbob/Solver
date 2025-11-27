package id.my.dsm.vrpsolver.optimization;

import java.util.List;

import id.my.dsm.vrpsolver.model.Location;
import id.my.dsm.vrpsolver.model.MatrixElement;
import id.my.dsm.vrpsolver.model.Solution;
import id.my.dsm.vrpsolver.model.Vehicle;

public interface Optimizer {
    List<Solution> optimize(List<MatrixElement> matrix, List<Location> places, List<Vehicle> vehicles, int depotPlaceIndex, boolean isRoundTrip);
}
