package org.openflexo.fml.rstasupport;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.swing.Icon;
import javax.swing.text.JTextComponent;

import org.fife.ui.autocomplete.Completion;
import org.fife.ui.autocomplete.CompletionProvider;
import org.openflexo.fml.rstasupport.JavaIconFactory;
import org.openflexo.foundation.fml.FMLCompilationUnit;
import org.openflexo.foundation.fml.completion.CancellationToken;
import org.openflexo.foundation.fml.completion.CompletionRequest;
import org.openflexo.foundation.fml.completion.CompletionResult;
import org.openflexo.foundation.fml.completion.FMLCompletion;
import org.openflexo.foundation.fml.completion.FMLCompletionEngine;
import org.openflexo.foundation.fml.completion.Kind;
import org.openflexo.foundation.fml.completion.Segment;
import org.openflexo.foundation.fml.completion.Trigger;
import org.openflexo.icon.FMLIconLibrary;

/**
 * The integrated editor side of the completion engine of {@code fml-completion} (CORE-F-42, UI-F-5): builds the request from a text component,
 * and turns what the engine proposes into the completions of RSyntaxTextArea. The engine reads the unit, so it runs where the editor reads the
 * model: in the thread of the editor.
 */
final class EngineCompletions {

	private static final FMLCompletionEngine ENGINE = FMLCompletionEngine.withRegisteredContributors();

	private EngineCompletions() {
	}

	/** @return what can be written at the caret of the component, given the unit of the last good parse */
	static CompletionResult complete(FMLCompilationUnit unit, JTextComponent component) {
		return ENGINE.complete(
				new CompletionRequest(unit, component.getText(), component.getCaretPosition(), Trigger.INVOKED, CancellationToken.NONE));
	}

	/** What RSyntaxTextArea sorts by: the relevance of the proposals of the editor itself is a few units */
	private static final int RELEVANCE_BASE = 1000;

	/**
	 * @param rank
	 *            the place of the proposal in the answer of the engine, which is ordered; the editor sorts its list by relevance then by
	 *            name, so the rank becomes a relevance, which keeps the order of the engine (and puts it before the editor's own items)
	 * @param count
	 *            the number of proposals of the answer
	 */
	static Completion toCompletion(CompletionProvider provider, FMLCompletion proposal, int rank, int count) {
		int relevance = RELEVANCE_BASE + count - rank;
		if (hasPlaceholders(proposal)) {
			return new EngineTemplateCompletion(provider, proposal, relevance);
		}
		return new EngineCompletion(provider, proposal, relevance);
	}

	private static boolean hasPlaceholders(FMLCompletion proposal) {
		return proposal.insertion().template().stream().anyMatch(s -> s instanceof Segment.Placeholder);
	}

	/**
	 * The template of RSyntaxTextArea: {@code ${name}} for a place to fill in (the same name is the same place, so a name used twice is
	 * numbered), {@code ${cursor}} for the end, {@code $$} for a dollar sign.
	 */
	static String toTemplate(List<Segment> segments) {
		StringBuilder sb = new StringBuilder();
		Set<String> names = new HashSet<>();
		for (Segment segment : segments) {
			if (segment instanceof Segment.Text text) {
				sb.append(text.text().replace("$", "$$"));
			}
			else if (segment instanceof Segment.Placeholder placeholder) {
				String name = placeholder.defaultText().isBlank() ? "arg" + placeholder.index() : placeholder.defaultText().replace("}", "");
				while (!names.add(name)) {
					name = name + "_" + placeholder.index();
				}
				sb.append("${").append(name).append('}');
			}
			else {
				sb.append("${cursor}");
			}
		}
		return sb.toString();
	}

	/** The documentation window of RSyntaxTextArea shows HTML: what the engine gives is text */
	static String toHtml(FMLCompletion proposal) {
		String documentation = proposal.documentation() != null ? proposal.documentation().get() : null;
		StringBuilder sb = new StringBuilder("<html><b>").append(escape(proposal.label())).append("</b>");
		if (proposal.detail() != null) {
			sb.append(' ').append(escape(proposal.detail()));
		}
		if (documentation != null && !documentation.isBlank()) {
			sb.append("<hr>").append(escape(documentation).replace("\n", "<br>"));
		}
		return sb.toString();
	}

	private static String escape(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}

	static Icon iconOf(Kind kind) {
		JavaIconFactory icons = JavaIconFactory.get();
		switch (kind) {
			case CONCEPT:
				return FMLIconLibrary.FLEXO_CONCEPT_ICON;
			case MODEL:
				return FMLIconLibrary.VIRTUAL_MODEL_ICON;
			case PROPERTY:
				return FMLIconLibrary.FLEXO_ROLE_ICON;
			case BEHAVIOUR:
				return FMLIconLibrary.ACTION_SCHEME_ICON;
			case METHOD:
				return icons.getIcon(JavaIconFactory.METHOD_PUBLIC_ICON);
			case TYPE:
				return icons.getIcon(JavaIconFactory.CLASS_ICON);
			case VARIABLE:
				return icons.getIcon(JavaIconFactory.LOCAL_VARIABLE_ICON);
			case ANNOTATION:
				return icons.getIcon(JavaIconFactory.INTERFACE_ICON);
			case SNIPPET:
				return icons.getIcon(JavaIconFactory.TEMPLATE_ICON);
			default:
				return null;
		}
	}
}
