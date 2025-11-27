package id.my.dsm.vrpsolver;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;

import id.my.dsm.vrpsolver.logging.Logger;
import id.my.dsm.vrpsolver.model.Location;
import id.my.dsm.vrpsolver.model.MatrixElement;
import id.my.dsm.vrpsolver.model.Solution;
import id.my.dsm.vrpsolver.model.Vehicle;
import id.my.dsm.vrpsolver.optimization.SavingMatrixOptimizer;
import id.my.dsm.vrpsolver.utils.MatrixUtils;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;

public class SavingMatrixOptimizerTest {

    @Mock
    private Logger logger;

    private SavingMatrixOptimizer optimizer;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        doNothing().when(logger).d(anyString(), anyString());
        doNothing().when(logger).e(anyString(), anyString());
        optimizer = new SavingMatrixOptimizer(logger);
        MatrixUtils.setLogger(logger);
    }

    @Test
    public void testOptimize() {
        // Create a simple test case
        List<Location> places = new ArrayList<>();
        places.add(new Location(null, Location.Profile.SOURCE, 0));
        places.add(new Location(null, Location.Profile.DESTINATION, 10));
        places.add(new Location(null, Location.Profile.DESTINATION, 10));

        List<MatrixElement> matrix = new ArrayList<>();
        matrix.add(new MatrixElement(places.get(0), places.get(1), 10));
        matrix.add(new MatrixElement(places.get(0), places.get(2), 20));
        matrix.add(new MatrixElement(places.get(1), places.get(0), 10));
        matrix.add(new MatrixElement(places.get(1), places.get(2), 5));
        matrix.add(new MatrixElement(places.get(2), places.get(0), 20));
        matrix.add(new MatrixElement(places.get(2), places.get(1), 5));

        MatrixUtils.calculateDistanceSavingValue(places, matrix);

        List<Vehicle> vehicles = new ArrayList<>();
        vehicles.add(new Vehicle.Builder().withCapacity(20).build());

        List<Solution> solutions = optimizer.optimize(matrix, places, vehicles, 0, true);

        assertEquals(3, solutions.size());
        assertEquals(places.get(0), solutions.get(0).getOrigin());
        assertEquals(places.get(1), solutions.get(0).getDestination());
        assertEquals(places.get(1), solutions.get(1).getOrigin());
        assertEquals(places.get(2), solutions.get(1).getDestination());
        assertEquals(places.get(2), solutions.get(2).getOrigin());
        assertEquals(places.get(0), solutions.get(2).getDestination());
    }
}
