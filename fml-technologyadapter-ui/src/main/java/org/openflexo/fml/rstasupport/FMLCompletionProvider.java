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

import java.awt.Point;
import java.util.List;

import javax.swing.text.JTextComponent;

import org.fife.ui.autocomplete.Completion;
import org.fife.ui.autocomplete.LanguageAwareCompletionProvider;
import org.fife.ui.autocomplete.ParameterizedCompletion;
import org.openflexo.fml.controller.FMLTechnologyAdapterController;
import org.openflexo.foundation.FlexoServiceManager;
import org.openflexo.foundation.fml.FMLCompilationUnit;

/**
 * Completion provider of the FML editor.
 *
 * @author Robert Futrell
 * @version 1.0
 */
public class FMLCompletionProvider extends LanguageAwareCompletionProvider {

	/**
	 * The provider used for source code, kept here since it's used so much.
	 */
	private FMLSourceCompletionProvider sourceProvider;

	private FMLCompilationUnit cu;

	/**
	 * The {@link FMLTechnologyAdapterController}
	 */
	private final FMLTechnologyAdapterController fmlTAController;

	public FMLCompletionProvider(FMLTechnologyAdapterController fmlTAController) {
		this(fmlTAController, null);
	}

	/**
	 * @param serviceManager
	 *            the service manager to use when there is no controller of the technology adapter (a host without the whole application,
	 *            a test); null otherwise
	 */
	public FMLCompletionProvider(FMLTechnologyAdapterController fmlTAController, FlexoServiceManager serviceManager) {

		super(new FMLSourceCompletionProvider(fmlTAController, serviceManager));
		this.fmlTAController = fmlTAController;
		this.sourceProvider = (FMLSourceCompletionProvider) getDefaultCompletionProvider();
		sourceProvider.setJavaProvider(this);
		// In comments too, the completion engine answers
		setCommentCompletionProvider(sourceProvider);
		setDocCommentCompletionProvider(sourceProvider);
	}

	public FMLTechnologyAdapterController getFMLTechnologyAdapterController() {
		return fmlTAController;
	}

	/**
	 * Defers to the source-analyzing completion provider.
	 *
	 * @return The already entered text.
	 */
	@Override
	public String getAlreadyEnteredText(JTextComponent comp) {
		return sourceProvider.getAlreadyEnteredText(comp);
	}

	public synchronized FMLCompilationUnit getCompilationUnit() {
		return cu;
	}

	@Override
	public List<Completion> getCompletionsAt(JTextComponent tc, Point p) {
		return sourceProvider.getCompletionsAt(tc, p);
	}

	@Override
	public List<ParameterizedCompletion> getParameterizedCompletions(JTextComponent tc) {
		return null;
	}

	public synchronized void setCompilationUnit(FMLCompilationUnit cu) {
		if (cu == null) {
			System.out.println("setCompilationUnit with null ????");
			Thread.dumpStack();
		}
		this.cu = cu;
	}

}
