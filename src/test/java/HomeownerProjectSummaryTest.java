import static org.junit.Assert.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.Test;

public class HomeownerProjectSummaryTest {

    private static final int DEFAULT_TIMEOUT = 2000;

    private HomeownerDAO.ProjectSummary createProject(BigDecimal budget, BigDecimal spent) {
        return new HomeownerDAO.ProjectSummary(
                1,
                "Test House Project",
                "Bahria Town",
                "Test Supervisor",
                50,
                "In Progress",
                budget,
                spent,
                LocalDateTime.of(2026, 12, 10, 9, 0)
        );
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_getRemainingBudget_normalSpending() {
        HomeownerDAO.ProjectSummary project = createProject(
                new BigDecimal("5000000"),
                new BigDecimal("1750000")
        );
        BigDecimal expected = new BigDecimal("3250000");
        assertEquals("remaining budget under total budget", expected, project.getRemainingBudget());
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_getRemainingBudget_exactBudgetSpent() {
        HomeownerDAO.ProjectSummary project = createProject(
                new BigDecimal("1000000"),
                new BigDecimal("1000000")
        );
        BigDecimal expected = BigDecimal.ZERO;
        assertEquals("remaining budget when fully spent", expected, project.getRemainingBudget());
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_getRemainingBudget_overBudgetNegative() {
        HomeownerDAO.ProjectSummary project = createProject(
                new BigDecimal("1000000"),
                new BigDecimal("1250000")
        );
        BigDecimal expected = new BigDecimal("-250000");
        assertEquals("remaining budget when spending exceeds budget", expected, project.getRemainingBudget());
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_getRemainingBudget_nullValuesDefaultToZero() {
        HomeownerDAO.ProjectSummary project = createProject(null, null);
        BigDecimal expected = BigDecimal.ZERO;
        assertEquals("remaining budget with null inputs", expected, project.getRemainingBudget());
    }

    @Test(timeout = DEFAULT_TIMEOUT)
    public void test_photoSummaryToString_includesIdTitleAndProject() {
        HomeownerDAO.PhotoSummary photo = new HomeownerDAO.PhotoSummary(
                7,
                "House 12",
                "Brickwork",
                "Structure",
                "Ground floor wall",
                "site-photos/sample.jpg",
                LocalDateTime.of(2026, 12, 10, 14, 0)
        );
        String expected = "Photo 7 - Brickwork (House 12)";
        assertEquals("formatted photo dropdown label", expected, photo.toString());
    }
}
