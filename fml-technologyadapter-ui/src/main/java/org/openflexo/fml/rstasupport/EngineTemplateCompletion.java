package org.openflexo.fml.rstasupport;

import javax.swing.Icon;
import javax.swing.text.JTextComponent;

import org.fife.ui.autocomplete.CompletionProvider;
import org.openflexo.foundation.fml.completion.FMLCompletion;

/** A proposal of the completion engine that has places to fill in: a call whose arguments are tabulated (CORE-F-42) */
public class EngineTemplateCompletion extends FMLTemplateCompletion {

	private final FMLCompletion proposal;

	EngineTemplateCompletion(CompletionProvider provider, FMLCompletion proposal, int relevance) {
		super(provider, proposal.label(), proposal.label() + (proposal.detail() != null ? " " + proposal.detail() : ""),
				EngineCompletions.toTemplate(proposal.insertion().template()), proposal.detail());
		this.proposal = proposal;
		setRelevance(relevance);
	}

	/** Only what follows the last dot is replaced: {@code first.des} becomes {@code first.describe(...)}, the receiver stays */
	@Override
	public String getAlreadyEntered(JTextComponent comp) {
		String entered = getProvider().getAlreadyEnteredText(comp);
		return entered.substring(entered.lastIndexOf('.') + 1);
	}

	public FMLCompletion getProposal() {
		return proposal;
	}

	@Override
	public String getSummary() {
		return EngineCompletions.toHtml(proposal);
	}

	@Override
	public Icon getIcon() {
		return EngineCompletions.iconOf(proposal.kind());
	}
}
