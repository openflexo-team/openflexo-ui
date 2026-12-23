package org.openflexo.fml.rstasupport;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JTextArea;
import javax.swing.text.JTextComponent;

import org.fife.ui.autocomplete.Completion;
import org.junit.BeforeClass;
import org.junit.Test;
import org.openflexo.foundation.fml.FMLCompilationUnit;
import org.openflexo.foundation.fml.completion.FMLCompletion;
import org.openflexo.foundation.fml.completion.Insertion;
import org.openflexo.foundation.fml.completion.Kind;
import org.openflexo.foundation.fml.completion.Segment;
import org.openflexo.foundation.fml.completion.TextRange;
import org.openflexo.foundation.fml.parser.FMLCompilationUnitParser;
import org.openflexo.foundation.fml.rm.CompilationUnitResource;
import org.openflexo.foundation.test.OpenflexoTestCase;

/**
 * CORE-F-42, UI-F-5: the integrated editor completes through the engine of {@code fml-completion}. The provider is asked what the editor
 * asks it, on a text component whose text is being typed (it does not parse) and a unit of the last good parse.
 */
public class TestEngineCompletionsInEditor extends OpenflexoTestCase {

	private static final String FIXTURE_URI = "http://openflexo.org/test/TestResourceCenter/TestDerivedInspector.fml";

	private static final String SHOP = "model Shop {\n  concept Box {\n    String label;\n    public String describe(String prefix, int times) {\n"
			+ "      return prefix;\n    }\n  }\n  Box first;\n  public int add(int a) {\n    return a;\n  }\n}\n";

	private static CompilationUnitResource resource;
	private static FMLCompilationUnit unit;

	@BeforeClass
	public static void setUp() throws Exception {
		instanciateTestServiceManager();
		resource = serviceManager.getVirtualModelLibrary().getCompilationUnitResource(FIXTURE_URI);
		assertNotNull(resource);
		unit = new FMLCompilationUnitParser().parse(SHOP, resource.getCompilationUnit().getFMLModelFactory(), m -> null, true);
		unit.setResource(resource);
	}

	private static List<Completion> complete(String replaced, String by) {
		String typed = SHOP.replace(replaced, by);
		JTextComponent text = new JTextArea(typed.replace("|", ""));
		text.setCaretPosition(typed.indexOf('|'));
		FMLCompletionProvider provider = new FMLCompletionProvider(new JarManager(), null, serviceManager);
		provider.setCompilationUnit(unit);
		return provider.getDefaultCompletionProvider().getCompletions(text);
	}

	private static List<String> inputs(List<Completion> completions) {
		return completions.stream().map(Completion::getInputText).collect(Collectors.toList());
	}

	@Test
	public void membersAfterADotAreTheOnesOfTheEngine() {
		List<Completion> completions = complete("      return prefix;", "      first.|");
		assertTrue(inputs(completions).toString(), inputs(completions).containsAll(List.of("label", "describe")));
		Completion label = completions.stream().filter(c -> c.getInputText().equals("label")).findFirst().get();
		assertTrue(label instanceof EngineCompletion);
		assertEquals("label", label.getReplacementText());
		assertNotNull(label.getIcon());
		// A call is a template: its arguments are places to fill in
		Completion describe = completions.stream().filter(c -> c.getInputText().equals("describe")).findFirst().get();
		assertTrue(describe instanceof EngineTemplateCompletion);
		assertNotNull(describe.getIcon());
		assertTrue(describe.getSummary(), describe.getSummary().contains("describe"));
	}

	@Test
	public void choosingACallAfterADotKeepsTheReceiver() {
		JTextArea text = new JTextArea(SHOP.replace("      return prefix;", "      first.des"));
		text.setCaretPosition(text.getText().indexOf("first.des") + "first.des".length());
		List<Completion> completions = completionsAt(text);
		Completion describe = completions.stream().filter(c -> c.getInputText().equals("describe")).findFirst().get();
		assertTrue(describe instanceof EngineTemplateCompletion);
		// Only what follows the last dot is replaced
		assertEquals("des", describe.getAlreadyEntered(text));
		Completion label = complete("      return prefix;", "      first.lab|").get(0);
		JTextArea other = new JTextArea(SHOP.replace("      return prefix;", "      first.lab"));
		other.setCaretPosition(other.getText().indexOf("first.lab") + "first.lab".length());
		assertEquals("lab", label.getAlreadyEntered(other));
	}

	@Test
	public void theOrderOfTheEngineIsKeptByTheEditor() {
		// The editor sorts by relevance, then by name: the engine's order must survive it (the same case first, the names before the keywords)
		List<String> inputs = inputs(complete("  public int add(int a) {", "  public int sub(Bo|"));
		assertEquals("Box", inputs.get(0));
		List<String> statement = inputs(complete("      return prefix;", "      |"));
		assertTrue(statement.toString(), statement.indexOf("first") < statement.indexOf("while"));
	}

	private static List<Completion> completionsAt(JTextComponent text) {
		FMLCompletionProvider provider = new FMLCompletionProvider(new JarManager(), null, serviceManager);
		provider.setCompilationUnit(unit);
		return provider.getDefaultCompletionProvider().getCompletions(text);
	}

	@Test
	public void theTypedPrefixFilters() {
		assertEquals(List.of("describe"), inputs(complete("      return prefix;", "      first.des|")));
	}

	@Test
	public void theNamesOfThePlaceAndTheTemplatesOfTheStatements() {
		List<Completion> completions = complete("      return prefix;", "      |");
		List<String> inputs = inputs(completions);
		assertTrue(inputs.toString(), inputs.containsAll(List.of("prefix", "times", "this", "first", "log", "while")));
		// The keyword and the two templates of if are all proposed, as in the language server
		assertEquals(inputs.toString(), 3, inputs.stream().filter(s -> s.equals("if")).count());
		assertEquals(2, completions.stream().filter(c -> c.getInputText().equals("if") && c instanceof FMLTemplateCompletion).count());
		// The names of the unit come before the templates
		assertTrue(inputs.indexOf("prefix") < inputs.indexOf("if"));
	}

	@Test
	public void typesInTheArgumentsOfABehaviour() {
		List<String> inputs = inputs(complete("  public int add(int a) {", "  public int sub(|"));
		assertTrue(inputs.toString(), inputs.containsAll(List.of("int", "String", "Box", "TestDerivedInspector")));
		assertFalse(inputs.contains("if"));
		assertFalse(inputs.contains("void"));
	}

	@Test
	public void nothingInAStringOrAComment() {
		assertTrue(complete("      return prefix;", "      x = \"a|").isEmpty());
		// A comment proposes its marks only
		assertEquals(List.of("FIXME:", "TODO:"), inputs(complete("      return prefix;", "      // a comment |")));
	}

	@Test
	public void templateSyntaxOfTheEditor() {
		// ${name} for a place, ${cursor} for the end, a dollar sign is doubled; a name that is used twice is numbered
		assertEquals("greet(${who}, ${times})${cursor}", EngineCompletions.toTemplate(List.of(new Segment.Text("greet("),
				new Segment.Placeholder(1, "who"), new Segment.Text(", "), new Segment.Placeholder(2, "times"), new Segment.Text(")"),
				new Segment.Cursor())));
		assertEquals("a$$b(${x}, ${x_2})", EngineCompletions.toTemplate(List.of(new Segment.Text("a$b("), new Segment.Placeholder(1, "x"),
				new Segment.Text(", "), new Segment.Placeholder(2, "x"), new Segment.Text(")"))));
		assertEquals("f(${arg1})", EngineCompletions.toTemplate(List.of(new Segment.Text("f("), new Segment.Placeholder(1, " "), new Segment.Text(")"))));
	}

	@Test
	public void theImportOfAJavaClassIsAddedAtTheInsertion() throws Exception {
		String typed = SHOP.replace("      return prefix;", "      x = new ArrayLi|");
		JTextArea text = new JTextArea(typed.replace("|", ""));
		text.setCaretPosition(typed.indexOf('|'));
		EngineCompletion list = (EngineCompletion) completionsAt(text).stream()
				.filter(c -> c instanceof EngineCompletion e && "java.util.ArrayList".equals(e.getProposal().detail())).findFirst().get();
		EngineCompletions.applyAdditionalEdits(text.getDocument(), list.getProposal());
		assertTrue(text.getText(), text.getText().startsWith("import java.util.ArrayList;\n\nmodel Shop"));
	}

	@Test
	public void documentationIsHtmlAndComputedOnDemand() {
		int[] calls = { 0 };
		FMLCompletion proposal = FMLCompletion.of("a<b", Kind.PROPERTY, Insertion.text(TextRange.empty(0), "a<b")).withDetail("List<String>")
				.withDocumentation(() -> {
					calls[0]++;
					return "x & y\nnext";
				});
		assertEquals(0, calls[0]);
		String html = EngineCompletions.toHtml(proposal);
		assertEquals(1, calls[0]);
		assertEquals("<html><b>a&lt;b</b> List&lt;String&gt;<hr>x &amp; y<br>next", html);
	}
}
