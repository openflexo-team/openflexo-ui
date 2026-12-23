/*
 * 03/21/2010
 *
 * Copyright (C) 2010 Robert Futrell
 * robert_futrell at users.sourceforge.net
 * http://fifesoft.com/rsyntaxtextarea
 *
 * This library is distributed under a modified BSD license.  See the included
 * RSTALanguageSupport.License.txt file for details.
 */
package org.openflexo.fml.rstasupport;

import java.awt.Cursor;
import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;

import javax.swing.text.JTextComponent;

import org.fife.ui.autocomplete.Completion;
import org.fife.ui.autocomplete.DefaultCompletionProvider;
import org.openflexo.fml.controller.FMLTechnologyAdapterController;
import org.openflexo.foundation.FlexoServiceManager;
import org.openflexo.foundation.fml.FMLCompilationUnit;
import org.openflexo.foundation.fml.completion.CompletionResult;
import org.openflexo.foundation.fml.completion.FMLCompletion;
import org.openflexo.logging.FlexoLogger;

/**
 * The provider of the completions of the FML editor outside and inside comments: what the completion engine of {@code fml-completion} proposes
 * at the caret (CORE-F-42), as completions of RSyntaxTextArea.
 */
public class FMLSourceCompletionProvider extends DefaultCompletionProvider {

	protected static final Logger logger = FlexoLogger.getLogger(FMLSourceCompletionProvider.class.getPackage().getName());

	/**
	 * The parent completion provider.
	 */
	private FMLCompletionProvider fmlProvider;

	/**
	 * The {@link FMLTechnologyAdapterController}
	 */
	private final FMLTechnologyAdapterController fmlTAController;

	/** Used when there is no controller of the technology adapter */
	private final FlexoServiceManager serviceManager;

	FMLSourceCompletionProvider(FMLTechnologyAdapterController fmlTAController) {
		this(fmlTAController, null);
	}

	/**
	 * @param serviceManager
	 *            the service manager to use when there is no controller of the technology adapter (a host without the whole application,
	 *            a test); null otherwise
	 */
	FMLSourceCompletionProvider(FMLTechnologyAdapterController fmlTAController, FlexoServiceManager serviceManager) {
		this.fmlTAController = fmlTAController;
		this.serviceManager = serviceManager;
		setParameterizedCompletionParams('(', ", ", ')');
		setAutoActivationRules(false, ".@"); // activate after a dot (members) and an at sign (annotations)
	}

	public FMLTechnologyAdapterController getFMLTechnologyAdapterController() {
		return fmlTAController;
	}

	public FlexoServiceManager getServiceManager() {
		if (getFMLTechnologyAdapterController() != null) {
			return getFMLTechnologyAdapterController().getServiceManager();
		}
		return serviceManager;
	}

	public FMLCompletionProvider getFMLProvider() {
		return fmlProvider;
	}

	public FMLCompilationUnit getCompilationUnit() {
		return getFMLProvider().getCompilationUnit();
	}

	public List<Completion> getCompletionsAt(JTextComponent tc, Point p) {
		getCompletionsImpl(tc); // Force loading of completions
		return super.getCompletionsAt(tc, p);
	}

	/**
	 * This is the main method where completions are computed: what the completion engine proposes at the caret (CORE-F-42).
	 */
	@Override
	protected List<Completion> getCompletionsImpl(JTextComponent comp) {

		comp.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));

		try {

			completions = new ArrayList<>();

			FMLCompilationUnit cu = fmlProvider.getCompilationUnit();
			if (cu == null) {
				return completions; // empty
			}

			CompletionResult result = EngineCompletions.complete(cu, comp);
			// What the engine proposes, in its order: its relevance is its rank
			List<Completion> returned = new ArrayList<>();
			int rank = 0;
			for (FMLCompletion proposal : result.items()) {
				returned.add(EngineCompletions.toCompletion(this, proposal, rank++, result.items().size()));
			}

			// The list the editor asks tooltips of is sorted
			completions = new ArrayList<>(returned);
			Collections.sort(completions);

			return returned;

		} finally {
			comp.setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
		}

	}

	@Override
	protected boolean isValidChar(char ch) {
		return Character.isJavaIdentifierPart(ch) || ch == '.';
	}

	void setJavaProvider(FMLCompletionProvider javaProvider) {
		this.fmlProvider = javaProvider;
	}

}
