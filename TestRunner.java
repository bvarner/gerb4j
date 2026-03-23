import org.junit.runner.JUnitCore;
import org.junit.runner.Result;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import com.varnernet.gerb4j.*;

@RunWith(Suite.class)
@Suite.SuiteClasses({
    ApertureTransformationTest.class,
    FormatSpecificationTest.class,
    GerberParserTest.class,
    LoadPolarityTest.class,
    MacroExpressionEvaluatorTest.class,
    MacroVariableIntegrationTest.class,
    MirrorTest.class,
    PolarityTest.class,
    SetCurrentApertureTest.class,
    UcamcoSpecComplianceTest.class
})
public class TestRunner {
    public static void main(String[] args) {
        Result result = JUnitCore.runClasses(
            ApertureTransformationTest.class,
            FormatSpecificationTest.class,
            GerberParserTest.class,
            LoadPolarityTest.class,
            MacroExpressionEvaluatorTest.class,
            MacroVariableIntegrationTest.class,
            MirrorTest.class,
            PolarityTest.class,
            SetCurrentApertureTest.class,
            UcamcoSpecComplianceTest.class
        );
        
        System.out.println("\n=== TEST SUMMARY ===");
        System.out.println("Tests run: " + result.getRunCount());
        System.out.println("Failures: " + result.getFailureCount());
        System.out.println("Errors: " + result.getErrorCount());
        System.out.println("Ignored: " + result.getIgnoreCount());
        System.out.println("Success: " + result.wasSuccessful());
        
        if (!result.wasSuccessful()) {
            System.out.println("\n=== FAILURES ===");
            result.getFailures().forEach(f -> System.out.println(f.getTestHeader() + ": " + f.getMessage()));
            
            System.out.println("\n=== ERRORS ===");
            result.getErrors().forEach(e -> System.out.println(e.getTestHeader() + ": " + e.getMessage()));
        }
        
        System.exit(result.wasSuccessful() ? 0 : 1);
    }
}

