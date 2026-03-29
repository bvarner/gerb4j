package com.varnernet.gerb4j;

import org.junit.Test;
import org.parboiled.Parboiled;
import org.parboiled.parserunners.ReportingParseRunner;
import org.parboiled.support.ParsingResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.logging.Logger;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Test to verify that regions (G36/G37) are properly parsed and recorded.
 */
public class RegionRenderingTest {

    private static final Logger LOG = Logger.getLogger(RegionRenderingTest.class.getName());

    @Test
    public void testRegionsParsed() throws Exception {
        String content =
                new String(
                        Files.readAllBytes(
                                Paths.get("src/test/resources/layers/2-13-2_Polarities_and_Apertures.gbr")));
        // Must strip whitespace to match parser expectations
        content = content.replaceAll("\\s+", "");

        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(content);

        if (!result.matched && result.hasErrors()) {
            result.parseErrors.forEach(e -> LOG.warning("Parse error: " + e));
        }

        assertTrue("Parse failed", result.matched);
        GerberContext ctx = (GerberContext) result.resultValue;

        // This file should have regions
        int regionCount = ctx.getRegions().size();
        LOG.info("Regions parsed: " + regionCount);
        assertTrue("Should have parsed regions", regionCount > 0);

        // Check that regions have polarity information
        for (var region : ctx.getRegions()) {
            LOG.info("  Region polarity: " + region.getPolarity());
            assertNotNull("Region should have polarity", region.getPolarity());
            assertNotNull("Region should have path", region.getPath());
        }
    }

    @Test
    public void testOperationsParsed() throws Exception {
        String content =
                new String(
                        Files.readAllBytes(
                                Paths.get("src/test/resources/layers/2-13-2_Polarities_and_Apertures.gbr")));
        // Must strip whitespace to match parser expectations
        content = content.replaceAll("\\s+", "");

        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(content);

        if (!result.matched && result.hasErrors()) {
            result.parseErrors.forEach(e -> LOG.warning("Parse error: " + e));
        }

        assertTrue("Parse failed", result.matched);
        GerberContext ctx = (GerberContext) result.resultValue;

        int opCount = ctx.getTopLevelOperations().size();
        LOG.info("Operations parsed: " + opCount);
        assertTrue("Should have parsed operations", opCount > 0);

        // Print first few drawing operations
        int count = 0;
        for (var item : ctx.getTopLevelOperations()) {
            if (count >= 10) break;
            if (item instanceof com.varnernet.gerb4j.render.DrawingOperation op) {
                LOG.info("  " + op.getType() + " at " + op.getPoint() + " polarity=" + op.getPolarity());
                count++;
            }
        }
    }

    @Test
    public void testRegionRenderingDebug() throws Exception {
        String content =
                new String(
                        Files.readAllBytes(
                                Paths.get("src/test/resources/layers/2-13-2_Polarities_and_Apertures.gbr")));
        // Must strip whitespace to match parser expectations
        content = content.replaceAll("\\s+", "");

        GerberParser parser = Parboiled.createParser(GerberParser.class);
        ParsingResult<?> result = new ReportingParseRunner<>(parser.Start()).run(content);

        assertTrue("Parse failed", result.matched);
        GerberContext ctx = (GerberContext) result.resultValue;

        LOG.info("Regions parsed: " + ctx.getRegions().size());
        for (int i = 0; i < ctx.getRegions().size(); i++) {
            var region = ctx.getRegions().get(i);
            LOG.info("  Region " + i + ": polarity=" + region.getPolarity());
            LOG.info("    Path has points: " + (region.getPath().getCurrentPoint() != null));

            // Try to inspect the path bounds
            if (region.getPath().getCurrentPoint() != null) {
                LOG.info("    Path bounds: " + region.getPath().getBounds2D());
            }
        }
    }
}
