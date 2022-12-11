package com.varnernet.gerb4j;

import org.parboiled.Action;
import org.parboiled.BaseParser;
import org.parboiled.Context;
import org.parboiled.MatcherContext;
import org.parboiled.Rule;
import org.parboiled.annotations.BuildParseTree;
import org.parboiled.matchers.CustomMatcher;
import org.parboiled.support.Chars;
import org.parboiled.support.Var;

import java.util.ArrayList;
import java.util.Arrays;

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

    Rule D01() {
        return Sequence(
                Optional(String("X"), Integer()),
                Optional(String("Y"), Integer()),
                Optional(String("I"), Integer(), String("J"), Integer()),
                String("D01*")
        );
    }

    Rule D02() {
        return Sequence(
                Optional(String("X"), Integer()),
                Optional(String("Y"), Integer()),
                String("D02*")
        );
    }

    Rule D03() {
        return Sequence(
                Optional(String("X"), Integer()),
                Optional(String("Y"), Integer()),
                String("D03*")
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

    Rule Dnn() {
        Var<String> identifier = new Var();
        return Sequence(ApertureIdentifier(identifier), String("*"));
    }

    Rule G04() {
        return Sequence(String("G04"), AString(), String("*"));
    }

    Rule M02() {
        return String("M02*");
    }

    Rule LP() {
        return Sequence(
                String("%LP"),
                FirstOf(String("C"),
                        String("D")),
                String("*%")
        );
    }

    Rule LM() {
        return Sequence(
                String("%LM"),
                FirstOf(
                        String("N"),
                        String("XY"),
                        String("Y"),
                        String("X")
                ),
                String("*%")
        );
    }

    /**
     * Load rotation (rotation angle)
     *
     * @return
     */
    Rule LR() {
        Var<String> rotationAngle = new Var<>();
        return Sequence(
                String("%LR"),
                Decimal(rotationAngle),
                String("*%")
        );
    }

    /**
     * Load scaling (scaling factor)
     *
     * @return
     */
    Rule LS() {
        Var<String> scalingFactor = new Var<>();
        return Sequence(
                String("%LS"),
                Decimal(scalingFactor),
                String("*%")
        );
    }

    /**
     * The AD command creates an aperture, attaches the aperture attributes at that moment in the
     * attribute dictionary to it and adds it to the apertures dictionary.
     */
    Rule AD() {
        Var<GerberContext> gerber = new Var<>();
        Var<String> identifier = new Var<>();
        Var<Aperture> template = new Var<>();
        return Sequence(
                gerber.set((GerberContext) pop()),
                String("%AD"),
                ApertureIdentifier(identifier),
                FirstOf(
                        CircleAperture(template, identifier),
                        RectangleAperture(template, identifier),
                        ObroundAperture(template, identifier),
                        PolygonAperture(template, identifier),
                        TemplateCall(template, identifier)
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
        ArrayList<String> parameters = new ArrayList<>();
        Var<String> parameter = new Var<>() {
            @Override
            public boolean exitFrame() {
                // TODO: Determine if this actually works to load up the parameters in the proper order...
                parameters.add(get());
                return super.exitFrame();
            }
        };

        return Sequence(Name(macroName),
                Optional(Ch(','), Decimal(parameter), ZeroOrMore(Ch('X'), Decimal(parameter))),
                result.set(new TemplateAperture(identifier.get(), macroName.get(), parameters)));
    }


    Rule AM() {
        Var<String> macroName = new Var<>();
        return Sequence(
                String("%AM"),
                Name(macroName),
                Ch('*'),
                MacroBody(),
                Ch('%')
        );
    }

    Rule MacroBody() {
        return OneOrMore(FirstOf(Primitive(), VariableDefinition()));
    }

    Rule VariableDefinition() {
        return Sequence(
                MacroVariable(),
                Ch('='),
                Expr(),
                Ch('*'));
    }

    Rule Primitive() {
        return FirstOf(
                Sequence(Ch('0'), AString(), Ch('*')),
                Sequence(Ch('1'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Optional(Ch(','), Expr()), Ch('*')),
                Sequence(String("20"), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')),
                Sequence(String("21"), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')),
                Sequence(Ch('4'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), OneOrMore(Ch(','), Expr(), Ch(','), Expr()), Ch(','), Expr(), Ch('*')),
                Sequence(Ch('5'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*')),
                Sequence(Ch('7'), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch(','), Expr(), Ch('*'))
        );
    }

    Rule MacroVariable() {
        return Sequence(Ch('$'),
                FirstOf(
                        CharRange('1', '9'),
                        OneOrMore(Digit())
                ));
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
        return FirstOf(
                UnsignedDecimal(),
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
        return Sequence(String("%SR"), Ch('X'), PositiveInteger(),
                Ch('Y'), PositiveInteger(),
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

    Rule PositiveInteger() {
        return OneOrMore(Digit());
    }

    Rule Integer() {
        return Sequence(Optional(AnyOf("+-")), OneOrMore(Digit()));
    }

    Rule UnsignedDecimal() {
        return FirstOf(
                // Digit preceding decimal and digits after.
                Sequence(OneOrMore(Digit()), Optional(".", ZeroOrMore(Digit()))),
                // Decimal then digits after.
                Sequence(".", OneOrMore(Digit()))
        );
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
                AnyOf("._abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ$"),
                ZeroOrMore(AnyOf("._abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789")),
                result.set(match())
        );
    }

    Rule UserName() {
        return Sequence(
                AnyOf("_abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ$"),
                ZeroOrMore(AnyOf("._abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"))
        );
    }

    Rule AString() {
        return ZeroOrMore(new AnyExceptMatcher(new char[]{'*', '%'}));
    }

    Rule AField() {
        return ZeroOrMore(new AnyExceptMatcher(new char[]{'*', '%', ','}));
    }

    /**
     * A matcher that will match any character except those provided
     */
    private class AnyExceptMatcher extends CustomMatcher {
        private final char[] excludes;

        public AnyExceptMatcher(char[] excludes) {
            super("ANYBUT");
            this.excludes = excludes;
            Arrays.sort(this.excludes);
        }

        @Override
        public <V> boolean match(MatcherContext<V> context) {
            switch (context.getCurrentChar()) {
                case Chars.DEL_ERROR:
                case Chars.INS_ERROR:
                case Chars.RESYNC:
                case Chars.RESYNC_START:
                case Chars.RESYNC_END:
                case Chars.RESYNC_EOI:
                case Chars.EOI:
                    return false;
            }

            if (Arrays.binarySearch(excludes, context.getCurrentChar()) >= 0) {
                return false;
            }

            context.advanceIndex(1);
            context.createNode();
            return true;
        }

        @Override
        public boolean isSingleCharMatcher() {
            return false;
        }

        @Override
        public boolean canMatchEmpty() {
            return true;
        }

        @Override
        public boolean isStarterChar(char c) {
            return Arrays.binarySearch(excludes, c) == -1;
        }

        @Override
        public char getStarterChar() {
            return ' ';
        }
    }

    public boolean replaceTop(final Object v) {
        pop();
        push(v);
        return true;
    }
}
