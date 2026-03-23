package com.varnernet.gerb4j;

import org.parboiled.Action;
import org.parboiled.BaseParser;
import org.parboiled.Context;
import org.parboiled.Rule;
import org.parboiled.annotations.BuildParseTree;
import org.parboiled.support.Var;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.List;

/**
 * Basic Rules of the design of the GerberParser:
 * <p>
 * For the major sequence rules (Start() and Block()) any sub-rules expect the GerberContext to be at the top of the
 * value stack at method entry, and ensure that the top of the value stack is the GerberContext upon exit.
 */
@BuildParseTree
public class GerberParser extends BaseParser<Object> {
    Rule Start() {
        return Sequence(
                push(new GerberContext()),
                ZeroOrMore(FirstOf(
                        G04(),
                        MO(),
                        FS(),
                        AD(),
                        AM(),
                        Dnn(),
                        D01(),
                        D02(),
                        D03(),
                        G01(),
                        G02(),
                        G03(),
                        G75(),
                        LP(),
                        LM(),
                        LR(),
                        LS(),
                        RegionStatement(),
                        ABStatement(),
                        SRStatement(),
                        TF(),
                        TA(),
                        TO(),
                        TD()
                )),
                M02(),
                EOI);
    }


    Rule FS() {
        Var<GerberContext> gerber = new Var<>();

        Rule fsRule = Sequence(
                gerber.set((GerberContext) pop()),
                String("%FS"),
                String("LA"),
                String("X"),
                CoordinateDigits(), // push()
                String("Y"),
                CoordinateDigits(), // push()
                "*%",
                swap(), // invert and....
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        gerber.get().setFormat(new FormatSpecification((String) pop(), (String) pop()));
                        return true;
                    }
                },
                push(gerber.get())
        );
        return fsRule;
    }

    Rule CoordinateDigits() {
        return Sequence(Sequence(CharRange('1', '6'), CharRange('5', '6')), push(match()));
    }

    /**
     * Parses a coordinate value string (digits representing a coordinate in Gerber format).
     * Used by D01, D02, D03 commands to extract X/Y/I/J coordinate values.
     * Coordinates can be negative (e.g., -1240000 for -12.40000 in format 36).
     * @param result Variable to hold the parsed coordinate string
     * @return Rule matching coordinate digits and optional sign, setting the result
     */
    Rule CoordinateString(final Var<String> result) {
        return Sequence(Optional(AnyOf("+-")), OneOrMore(Digit()), result.set(match()));
    }

    /**
     * Mode command. Sets the file to either metric or imperial.
     *
     * @return
     */
    Rule MO() {
        Var<GerberContext> gerber = new Var<>();
        return Sequence(
                gerber.set((GerberContext) pop()),
                String("%MO"),
                FirstOf(
                        String("MM"),
                        String("IN")
                ),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        gerber.get().setMode(Mode.valueOf(match()));
                        return true;
                    }
                },
                String("*%"),
                push(gerber.get())
        );
    }

    /**
     * Operation D01
     * Linear or circular line segment by plotting from the current point to the coordinate pair in the command.
     */
    Rule D01() {
        Var<GerberContext> gerber = new Var<>();
        Var<String> xDest = new Var<>();
        Var<String> yDest = new Var<>();
        Var<String> xOffset = new Var<>();
        Var<String> yOffset = new Var<>();
        return Sequence(
                gerber.set((GerberContext) pop()),
                Optional(String("X"), CoordinateString(xDest)),
                Optional(String("Y"), CoordinateString(yDest)),
                Optional(String("I"), CoordinateString(xOffset), String("J"), CoordinateString(yOffset)),
                String("D01*"),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        GerberContext ctx = gerber.get();
                        // Update destination point if specified
                        if (xDest.get() != null || yDest.get() != null) {
                            double x = xDest.get() != null ? ctx.format.getX(xDest.get()) : (ctx.currentPoint != null ? ctx.currentPoint.getX() : 0.0);
                            double y = yDest.get() != null ? ctx.format.getY(yDest.get()) : (ctx.currentPoint != null ? ctx.currentPoint.getY() : 0.0);
                            ctx.setCurrentPoint(x, y);
                        }
                        return true;
                    }
                },
                push(gerber.get())
        );
    }

    /**
     * Moves the current point to the coordinate pair. No graphical object is created.
     */
    Rule D02() {
        Var<GerberContext> gerber = new Var<>();
        Var<String> xDest = new Var<>();
        Var<String> yDest = new Var<>();
        return Sequence(
                gerber.set((GerberContext) pop()),
                Optional(String("X"), CoordinateString(xDest)),
                Optional(String("Y"), CoordinateString(yDest)),
                String("D02*"),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        GerberContext ctx = gerber.get();
                        // Update current point if coordinates specified
                        if (xDest.get() != null || yDest.get() != null) {
                            double x = xDest.get() != null ? ctx.format.getX(xDest.get()) : (ctx.currentPoint != null ? ctx.currentPoint.getX() : 0.0);
                            double y = yDest.get() != null ? ctx.format.getY(yDest.get()) : (ctx.currentPoint != null ? ctx.currentPoint.getY() : 0.0);
                            ctx.setCurrentPoint(x, y);
                        }
                        return true;
                    }
                },
                push(gerber.get())
        );
    }

    /**
     * Creates a flash object by flashing the current aperture.
     * The origin of the aperture is positioned at the specified coordinate pair.
     */
    Rule D03() {
        Var<GerberContext> gerber = new Var<>();
        Var<String> xDest = new Var<>();
        Var<String> yDest = new Var<>();
        return Sequence(
                gerber.set((GerberContext) pop()),
                Optional(String("X"), CoordinateString(xDest)),
                Optional(String("Y"), CoordinateString(yDest)),
                String("D03*"),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        GerberContext ctx = gerber.get();
                        // Update flash position if coordinates specified
                        if (xDest.get() != null || yDest.get() != null) {
                            double x = xDest.get() != null ? ctx.format.getX(xDest.get()) : (ctx.currentPoint != null ? ctx.currentPoint.getX() : 0.0);
                            double y = yDest.get() != null ? ctx.format.getY(yDest.get()) : (ctx.currentPoint != null ? ctx.currentPoint.getY() : 0.0);
                            ctx.setCurrentPoint(x, y);
                        }
                        // Aperture flashing happens at current point with currently selected aperture
                        // The current point is set above and can be used by rendering code
                        return true;
                    }
                },
                push(gerber.get())
        );
    }

    Rule G01() {
        return String("G01*");
    }

    Rule G02() {
        return String("G02*");
    }

    Rule G03() {
        return String("G03*");
    }

    Rule G75() {
        return String("G75*");
    }

    /**
     * Set Current Aperture
     *
     * Selects the aperture to use for subsequent drawing operations.
     * The aperture must have been previously defined with an AD command.
     *
     * @return
     */
    Rule Dnn() {
        Var<GerberContext> gerber = new Var<>();
        Var<String> identifier = new Var<>();
        return Sequence(
                gerber.set((GerberContext) pop()),
                ApertureIdentifier(identifier),
                String("*"),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        // ApertureIdentifier includes the "D" prefix, so strip it
                        String id = identifier.get().substring(1);
                        gerber.get().setCurrentApertureId(id);
                        return true;
                    }
                },
                push(gerber.get())
        );
    }

    Rule G04() {
        Var<String> comment = new Var<>();
        // Comments are parsed and discarded (intentional behavior).
        // Comments are metadata that do not affect parsing logic or aperture definitions.
        // They are safely consumed and not stored in the context.
        return Sequence(String("G04"), AString(comment), String("*"));
    }

    /**
     * End Of File
     *
     * @return
     */
    Rule M02() {
        return String("M02*");
    }

    /**
     * Load Polarity Aperture Transformation
     * Sets the polarity mode for subsequent apertures and operations.
     *
     * @return
     */
    Rule LP() {
        Var<GerberContext> gerber = new Var<>();
        Var<String> polarityCode = new Var<>();
        return Sequence(
                gerber.set((GerberContext) pop()),
                String("%LP"),
                FirstOf(
                        String("C"),
                        String("D")
                ),
                polarityCode.set(match()),
                String("*%"),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        gerber.get().setPolarity(Polarity.fromCode(polarityCode.get()));
                        return true;
                    }
                },
                push(gerber.get())
        );
    }

    /**
     * Load Mirroring Aperture Transformation
     * Sets the mirroring mode for subsequent apertures and operations.
     *
     * @return
     */
    Rule LM() {
        Var<GerberContext> gerber = new Var<>();
        Var<String> mirrorCode = new Var<>();
        return Sequence(
                gerber.set((GerberContext) pop()),
                String("%LM"),
                FirstOf(
                        String("XY"),
                        String("N"),
                        String("X"),
                        String("Y")
                ),
                mirrorCode.set(match()),
                String("*%"),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        gerber.get().setMirroring(Mirror.fromCode(mirrorCode.get()));
                        return true;
                    }
                },
                push(gerber.get())
        );
    }

    /**
     * Load rotation (rotation angle)
     * Sets the rotation angle in degrees for subsequent apertures and operations.
     *
     * @return
     */
    Rule LR() {
        Var<GerberContext> gerber = new Var<>();
        Var<String> rotationAngle = new Var<>();
        return Sequence(
                gerber.set((GerberContext) pop()),
                String("%LR"),
                Decimal(rotationAngle),
                String("*%"),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        gerber.get().setRotation(Double.parseDouble(rotationAngle.get()));
                        return true;
                    }
                },
                push(gerber.get())
        );
    }

    /**
     * Load scaling (scaling factor)
     * Sets the scaling factor for subsequent apertures and operations.
     *
     * @return
     */
    Rule LS() {
        Var<GerberContext> gerber = new Var<>();
        Var<String> scalingFactor = new Var<>();
        return Sequence(
                gerber.set((GerberContext) pop()),
                String("%LS"),
                Decimal(scalingFactor),
                String("*%"),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        gerber.get().setScaling(Double.parseDouble(scalingFactor.get()));
                        return true;
                    }
                },
                push(gerber.get())
        );
    }

    /**
     * The AD command creates an aperture, attaches the aperture attributes at that moment in the
     * attribute dictionary to it and adds it to the aperture dictionary.
     * 
     * For template apertures (macros), evaluates macro variables with the provided parameters.
     */
    Rule AD() {
        Var<GerberContext> gerber = new Var<>();
        Var<String> identifier = new Var<>();
        Var<Aperture> template = new Var<>();
        Var<String> macroName = new Var<>();
        Var<List<String>> parameters = new Var<>(new ArrayList<>());
        
        return Sequence(
                gerber.set((GerberContext) pop()),
                String("%AD"),
                ApertureIdentifier(identifier),
                FirstOf(
                        CircleAperture(template, identifier),
                        RectangleAperture(template, identifier),
                        ObroundAperture(template, identifier),
                        PolygonAperture(template, identifier),
                        TemplateCallWithEvaluation(template, identifier, gerber, macroName, parameters)
                ),
                String("*%"),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        gerber.get().apertureDictionary.put(identifier.get(), template.get());
                        return true;
                    }
                },
                push(gerber.get())
        );
    }

    /**
     * Template aperture call with macro variable evaluation
     * Looks up macro in context, evaluates variables with parameters, and returns TemplateAperture
     */
    Rule TemplateCallWithEvaluation(
            final Var<Aperture> result,
            final Var<String> identifier,
            final Var<GerberContext> gerber,
            final Var<String> macroName,
            final Var<List<String>> parameters) {
        
        return Sequence(
                Name(macroName),
                Optional(Ch(','), AppendDecimalToList(parameters), ZeroOrMore(Ch('X'), AppendDecimalToList(parameters))),
                new Action() {
                    @Override
                    public boolean run(Context context) {
                        // Look up macro in context
                        MacroDefinition macro = gerber.get().getMacro(macroName.get());
                        
                        if (macro != null && !parameters.get().isEmpty()) {
                            // Evaluate macro variables with provided parameters
                            try {
                                Map<Integer, Double> evaluatedVars = macro.evaluateVariables(parameters.get());
                                // Create TemplateAperture with evaluated variables
                                TemplateAperture aperture = new TemplateAperture(
                                    identifier.get(), 
                                    macroName.get(), 
                                    parameters.get());
                                // Store evaluated variables for later use
                                aperture.setEvaluatedVariables(evaluatedVars);
                                // Set macro for origin calculation
                                aperture.setMacro(macro);
                                result.set(aperture);
                            } catch (Exception e) {
                                throw new RuntimeException(
                                    "Failed to evaluate macro " + macroName.get() + 
                                    " with parameters " + parameters.get() + ": " + e.getMessage(), e);
                            }
                        } else {
                            // No macro or no parameters - just create standard TemplateAperture
                            TemplateAperture aperture = new TemplateAperture(identifier.get(), macroName.get(), parameters.get());
                            if (macro != null) {
                                aperture.setMacro(macro);  // Set macro even without evaluation
                            }
                            result.set(aperture);
                        }
                        return true;
                    }
                }
        );
    }

    Rule CircleAperture(final Var<Aperture> result, final Var<String> identifier) {
        Var<String> diameter = new Var<>();
        Var<String> holeDiameter = new Var<>();
        return Sequence(String("C"), Ch(','), Decimal(diameter), Optional(Ch('X'), Decimal(holeDiameter)),
                result.set(new CircleAperture(identifier.get(), diameter.get(), holeDiameter.get())));
    }

    Rule RectangleAperture(final Var<Aperture> result, final Var<String> identifier) {
        Var<String> xSize = new Var<>();
        Var<String> ySize = new Var<>();
        Var<String> holeDiameter = new Var<>();
        return Sequence(String("R"), Ch(','), Decimal(xSize), Ch('X'), Decimal(ySize),
                Optional(Ch('X'), Decimal(holeDiameter)),
                result.set(new RectangleAperture(identifier.get(), xSize.get(), ySize.get(), holeDiameter.get())));
    }

    Rule ObroundAperture(final Var<Aperture> result, final Var<String> identifier) {
        Var<String> xSize = new Var<>();
        Var<String> ySize = new Var<>();
        Var<String> holeDiameter = new Var<>();
        return Sequence(String("O"), Ch(','), Decimal(xSize), Ch('X'), Decimal(ySize),
                Optional(Ch('X'), Decimal(holeDiameter)),
                result.set(new ObroundAperture(identifier.get(), xSize.get(), ySize.get(), holeDiameter.get())));
    }

    Rule PolygonAperture(final Var<Aperture> result, final Var<String> identifier) {
        Var<String> outerDiameter = new Var<>();
        Var<String> vertices = new Var<>();
        Var<String> rotation = new Var<>();
        Var<String> holeDiameter = new Var<>();

        return Sequence(String("P"), Ch(','), Decimal(outerDiameter), Ch('X'), Decimal(vertices),
                Optional(Ch('X'), Decimal(rotation),
                        Optional(Ch('X'), Decimal(holeDiameter))),
                result.set(new PolygonAperture(identifier.get(), outerDiameter.get(), vertices.get(),
                        rotation.get(), holeDiameter.get())));
    }

    Rule TemplateCall(final Var<Aperture> result, final Var<String> identifier) {
        Var<String> macroName = new Var<>();
        Var<List<String>> parameters = new Var<>(new ArrayList<>());

        return Sequence(Name(macroName),
                Optional(Ch(','), AppendDecimalToList(parameters), ZeroOrMore(Ch('X'), AppendDecimalToList(parameters))),
                result.set(new TemplateAperture(identifier.get(), macroName.get(), parameters.get())));
    }


    Rule AM() {
        return Sequence(
                String("%AM"),
                Name(new Var<>()),
                Ch('*'),
                MacroBody(new Var<>()),
                Ch('%')
        );
    }

    Rule MacroBody(final Var<MacroDefinition> ignored) {
        return OneOrMore(FirstOf(
                PrimitiveDefinition(),
                VariableDefinition(),
                CommentLine()
        ));
    }

    Rule PrimitiveDefinition() {
        return FirstOf(
                Sequence(Ch('0'), AString(new Var<>()), Ch('*')), // comment
                Sequence(Ch('1'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Optional(Ch(','), Expr()), Ch('*')), // circle
                Sequence(String("20"), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')), // vector line
                Sequence(String("21"), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')), // center line
                Sequence(Ch('4'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), OneOrMore(Ch(','), Expr(), Ch(','), Expr()), Ch(','), Expr(), Ch('*')), // outline
                Sequence(Ch('5'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')), // polygon
                Sequence(Ch('7'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')) // thermal
        );
    }

    Rule CommentLine() {
        return Sequence(Ch('0'), AString(new Var<>()), Ch('*'));
    }

    /**
     * Orig MacroVariable for original tests - just parsing without capturing
     */
    Rule MacroVariable() {
        return Sequence(Ch('$'),
                FirstOf(
                        CharRange('1', '9'),
                        OneOrMore(Digit())
                ));
    }

    /**
     * Parameterless VariableDefinition for testing
     */
    Rule VariableDefinition() {
        return Sequence(
                MacroVariable(),
                Ch('='),
                Expr(),
                Ch('*')
        );
    }

    /**
     * Parameterless Primitive for testing
     */
    Rule Primitive() {
        return FirstOf(
                Sequence(Ch('0'), AString(new Var<>()), Ch('*')), // comment
                Sequence(Ch('1'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Optional(Ch(','), Expr()), Ch('*')), // circle
                Sequence(String("20"), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')), // vector line
                Sequence(String("21"), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')), // center line
                Sequence(Ch('4'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), OneOrMore(Ch(','), Expr(), Ch(','), Expr()), Ch(','), Expr(), Ch('*')), // outline
                Sequence(Ch('5'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')), // polygon
                Sequence(Ch('7'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')) // thermal
        );
    }


    Rule Expr() {
        return FirstOf(
                OneOrMore(AnyOf("+-"), Term()),
                // expr [+-] term. Expand Expr here into a sequence of one or more of the things Expr matches.
                Sequence(
                        FirstOf(
                                OneOrMore(AnyOf("+-"), Term()),
                                Term()
                        ), OneOrMore(Sequence(AnyOf("+-"), Term()))),
                Term()
        );
    }

    Rule Term() {
        return FirstOf(
                // term [x/] factor. Expand Term here into a sequence of one or more of the things Term matches.
                Sequence(
                        FirstOf(
                                OneOrMore(AnyOf("x/"), Factor()),
                                Factor()
                        ), OneOrMore(Sequence(AnyOf("x/"), Factor()))),
                Factor()
        );
    }

    Rule Factor() {
        // Variables are handled via MacroVariable() rule.
        // Full expression evaluation including variable substitution is performed
        // in MacroExpressionEvaluator during macro instantiation (Phase 2 implementation).
        return FirstOf(
                UnsignedDecimal(new Var<>()),
                MacroVariable(),
                Sequence(Ch('('), Expr(), Ch(')'))
        );
    }

    Rule RegionStatement() {
        return Sequence(G36(), OneOrMore(Contour()), G37());
    }

    Rule Contour() {
        return Sequence(D02(), ZeroOrMore(FirstOf(D01(), G01(), G02(), G03())));
    }

    Rule G36() {
        return String("G36*");
    }

    Rule G37() {
        return String("G37*");
    }

    Rule ABStatement() {
        return Sequence(ABOpen(), Block(), ABClose());
    }

    Rule ABOpen() {
        Var<String> identifier = new Var();
        return Sequence(String("%AB"), ApertureIdentifier(identifier), String("*%"));
    }

    Rule ABClose() {
        return Sequence(String("%AB"), String("*%"));
    }

    Rule SRStatement() {
        return Sequence(SROpen(), Block(), SRClose());
    }

    /**
     * Step And Repeat
     *
     * @return
     */
    Rule SROpen() {
        // TDOO: Cleanup var usage.
        return Sequence(String("%SR"), Ch('X'), PositiveInteger(new Var<>()),
                Ch('Y'), PositiveInteger(new Var<>()),
                Ch('I'), Decimal(new Var<>()),
                Ch('J'), Decimal(new Var<>()),
                String("*%"));
    }

    Rule SRClose() {
        return Sequence(String("%SR"), String("*%"));
    }

    Rule Block() {
        return ZeroOrMore(
                FirstOf(
                        G04(),
                        MO(),
                        FS(),
                        AD(),
                        AM(),
                        Dnn(),
                        D01(),
                        D02(),
                        D03(),
                        G01(),
                        G02(),
                        G03(),
                        G75(),
                        LP(),
                        LM(),
                        LR(),
                        LS(),
                        RegionStatement(),
                        ABStatement(),
                        TF(),
                        TA(),
                        TO(),
                        TD()
                ));
    }

    Rule TF() {
        return Sequence(String("%TF"), FileAttributeName(),
                ZeroOrMore(String(","), AField()),
                String("*%"));
    }

    Rule TA() {
        return Sequence(String("%TA"), ApertureAttributeName(),
                ZeroOrMore(String(","), AField()),
                String("*%"));
    }

    Rule TO() {
        return Sequence(String("%TO"), ObjectAttributeName(),
                ZeroOrMore(String(","), AField()),
                String("*%"));
    }

    Rule TD() {
        return Sequence(String("%TD"),
                FirstOf(
                        FileAttributeName(),
                        ApertureAttributeName(),
                        ObjectAttributeName(),
                        UserName()
                ),
                String("*%")
        );
    }

    Rule FileAttributeName() {
        return FirstOf(
                String(".Part"),
                String(".FileFunction"),
                String(".FilePolarity"),
                String(".SameCoordinates"),
                String(".CreationDate"),
                String(".GenerationSoftware"),
                String(".ProjectId"),
                String(".MD5"),
                UserName()
        );
    }

    Rule ApertureAttributeName() {
        return FirstOf(
                String(".AperFunction"),
                String(".DrillTolerance"),
                String(".FlashText"),
                UserName());
    }

    Rule ObjectAttributeName() {
        return FirstOf(
                String(".N"),
                String(".P"),
                Sequence(String(".C"), String(",")),
                String(".CRot"),
                String(".CMfr"),
                String(".CVal"),
                String(".CMnt"),
                String(".CFtp"),
                String(".CPgN"),
                String(".CPgD"),
                String(".CHgt"),
                String(".CLbN"),
                String(".CLbD"),
                String(".CSup"),
                UserName());
    }

    Rule Digit() {
        return CharRange('0', '9');
    }

/*
    The UCamco specification claims that a Dnn() uses the unsigned_integer spec in section 4.6 Set Current Aperture Dnn.
    However, the actual PEG format never references this rule, as it imposes a more-strict match against Aperture names
    to avoid aperture definitions < 10.

    For the sake of my code coverage metrics and 'correctness' in this file, I'm commenting out this Rule.

    Rule UnsignedInteger() {
        return OneOrMore(Digit());
    }
*/

    Rule PositiveInteger(final Var<Integer> result) {
        return Sequence(OneOrMore(Digit()), result.set(Integer.parseInt(match())));
    }

    Rule Integer(final Var<Integer> result) {
        return Sequence(Optional(AnyOf("+-")), OneOrMore(Digit()), result.set(Integer.parseInt(match())));
    }

    Rule UnsignedDecimal(Var<String> result) {
        return Sequence(
                FirstOf(
                    // Digit preceding decimal and digits after.
                    Sequence(OneOrMore(Digit()), Optional(".", ZeroOrMore(Digit()))),
                    // Decimal then digits after.
                    Sequence(".", OneOrMore(Digit()))
                ),
                result.set(match()));
    }

    Rule AppendDecimalToList(Var<List<String>> results) {
        Var<String> result = new Var<>();
        return Sequence(Decimal(result), results.get().add(result.get()));
    }

    Rule Decimal(Var<String> result) {
        return Sequence(
                Optional(AnyOf("+-")),
                FirstOf(
                        Sequence(OneOrMore(Digit()), Optional(Ch('.'), ZeroOrMore(Digit()))),
                        Sequence(Ch('.'), OneOrMore(Digit()))
                ), result.set(match()));
    }

    /**
     * @param identifier Output variable set to matched identifier.
     * @return
     */
    Rule ApertureIdentifier(Var<String> identifier) {
        return Sequence(Sequence("D", ZeroOrMore("0"), CharRange('1', '9'), OneOrMore(Digit())), identifier.set(match()));
    }

    Rule Name(final Var<String> result) {
        return Sequence(
                Sequence(
                    AnyOf("._abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ$"),
                    ZeroOrMore(AnyOf("._abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"))),
                result.set(match())
        );
    }

    Rule UserName() {
        return Sequence(
                AnyOf("_abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ$"),
                ZeroOrMore(AnyOf("._abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"))
        );
    }

    Rule AString(Var<String> result) {
        return Sequence(ZeroOrMore(new AnyExceptMatcher(new char[]{'*', '%'})), result.set(match()));
    }

    Rule AField() {
        return ZeroOrMore(new AnyExceptMatcher(new char[]{'*', '%', ','}));
    }

    public boolean replaceTop(final Object v) {
        pop();
        push(v);
        return true;
    }
}
