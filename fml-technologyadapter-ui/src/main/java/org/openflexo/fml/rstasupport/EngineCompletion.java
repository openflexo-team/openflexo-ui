package org.openflexo.fml.rstasupport;

import java.awt.Graphics;

import javax.swing.Icon;

import org.fife.ui.autocomplete.CompletionProvider;
import org.openflexo.foundation.fml.completion.FMLCompletion;

/** A proposal of the completion engine that is plain text: a keyword, a type, a name, a property (CORE-F-42) */
public class EngineCompletion extends AbstractFMLSourceCompletion {

	private final FMLCompletion proposal;

	EngineCompletion(CompletionProvider provider, FMLCompletion proposal, int relevance) {
		super(provider, proposal.insertion().plainText());
		this.proposal = proposal;
		setShortDescription(proposal.detail());
		setRelevance(relevance);
	}

	public FMLCompletion getProposal() {
		return proposal;
	}

	@Override
	public String getInputText() {
		return proposal.label();
	}

	/** Read when the documentation window is shown: the engine computes it on demand */
	@Override
	public String getSummary() {
		return EngineCompletions.toHtml(proposal);
	}

	@Override
	public Icon getIcon() {
		return EngineCompletions.iconOf(proposal.kind());
	}

	@Override
	public void rendererText(Graphics g, int x, int y, boolean selected) {
		JavaShorthandCompletion.renderText(g, proposal.label(), proposal.detail(), x, y, selected);
	}

	@Override
	public boolean equals(Object obj) {
		return obj instanceof EngineCompletion other && other.proposal.equals(proposal);
	}

	@Override
	public int hashCode() {
		return proposal.hashCode();
	}
}
