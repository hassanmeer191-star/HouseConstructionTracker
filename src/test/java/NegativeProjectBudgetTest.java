//// Class: Project
//// Tests whether a negative project budget is rejected while keeping the previous budget unchanged.
//import org.junit.Test;
//import static org.junit.Assert.*;
//import java.math.BigDecimal;
//import java.time.LocalDate;
//public class NegativeProjectBudgetTest {
//@Test
//public void testNegativeProjectBudget() {
//Project project = new Project(1,"House Project","Rawalpindi",101,201,new BigDecimal("5000000"),LocalDate.now(),
//  LocalDate.now().plusMonths(6));
//project.setTotalBudget(new BigDecimal("-1000"));
//assertEquals(new BigDecimal("5000000"),project.getTotalBudget());
//}
//}