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

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.HashMap;
import java.util.Map;

import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.KeyStroke;
import javax.swing.Timer;
import javax.swing.event.CaretEvent;
import javax.swing.event.CaretListener;

import org.fife.rsta.ac.AbstractLanguageSupport;
import org.fife.rsta.ac.GoToMemberAction;
import org.fife.ui.autocomplete.AutoCompletion;
import org.fife.ui.autocomplete.Completion;
import org.fife.ui.rsyntaxtextarea.RSyntaxDocument;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.openflexo.fml.controller.FMLTechnologyAdapterController;
import org.openflexo.foundation.fml.completion.FMLCompletion;
import org.openflexo.fml.controller.widget.fmleditor.FMLEditorParser;
import org.openflexo.fml.controller.widget.fmleditor.FMLRSyntaxTextArea;
import org.openflexo.foundation.fml.FMLCompilationUnit;
import org.openflexo.foundation.fml.FlexoBehaviour;
import org.openflexo.foundation.fml.FlexoConcept;
import org.openflexo.foundation.fml.parser.FMLObjectNode;
import org.openflexo.foundation.fml.parser.fmlnodes.FMLCompilationUnitNode;
import org.openflexo.p2pp.RawSource.RawSourceFragment;

/**
 * Language support for FML
 * 
 * (Inspired from org.fife.rsta.ac.java.JavaLanguageSupport of Robert Futrell)
 *
 * @author sylvain
 */
public class FMLLanguageSupport extends AbstractLanguageSupport {

	/**
	 * Style for highlighting FML.
	 */
	public static String SYNTAX_STYLE_FML = "text/fml";

	/**
	 * Maps <tt>FMLEditorParser</tt>s to <tt>Info</tt> instances about them.
	 */
	private Map<FMLEditorParser, Info> parserToInfoMap;

	/**
	 * The {@link FMLTechnologyAdapterController}
	 */
	private FMLTechnologyAdapterController fmlTAController;

	/**
	 * Client property installed on text areas that points to a listener.
	 */
	private static final String PROPERTY_LISTENER = "org.openflexo.fml.rstasupport.FMLLanguageSupport.Listener";

	/**
	 * Constructor.
	 */
	public FMLLanguageSupport() {
		parserToInfoMap = new HashMap<>();
		setAutoActivationEnabled(true);
		setParameterAssistanceEnabled(true);
		setShowDescWindow(true);
	}

	/**
	 * Returns the completion provider running on a text area with this FML language support installed.
	 *
	 * @param textArea
	 *            The text area.
	 * @return The completion provider. This will be <code>null</code> if the text area does not have this <tt>FMLLanguageSupport</tt>
	 *         installed.
	 */
	public FMLCompletionProvider getCompletionProvider(RSyntaxTextArea textArea) {
		AutoCompletion ac = getAutoCompletionFor(textArea);
		return (FMLCompletionProvider) ac.getCompletionProvider();
	}

	/**
	 * Returns the FML parser running on a text area with this FML language support installed.
	 *
	 * @param textArea
	 *            The text area.
	 * @return The FML parser. This will be <code>null</code> if the text area does not have this <tt>FMLLanguageSupport</tt> installed.
	 */
	public FMLEditorParser getParser(RSyntaxTextArea textArea) {
		if (textArea instanceof FMLRSyntaxTextArea) {
			return ((FMLRSyntaxTextArea) textArea).getParser();
		}

		// Could be a parser for another language.
		Object parser = textArea.getClientProperty(PROPERTY_LANGUAGE_PARSER);

		if (parser instanceof FMLEditorParser) {
			return (FMLEditorParser) parser;
		}
		return null;
	}

	public FMLTechnologyAdapterController getFMLTechnologyAdapterController() {
		return fmlTAController;
	}

	public void setFMLTechnologyAdapterController(FMLTechnologyAdapterController fmlTAController) {
		this.fmlTAController = fmlTAController;
	}

	/**
	 * {@inheritDoc}
	 */
	@Override
	public void install(RSyntaxTextArea textArea) {

		FMLCompletionProvider p = new FMLCompletionProvider(getFMLTechnologyAdapterController());
		// Can't use createAutoCompletion(), as FML's is "special."
		AutoCompletion ac = new FMLAutoCompletion(p, textArea);
		ac.setListCellRenderer(new JavaCellRenderer());
		ac.setAutoCompleteEnabled(isAutoCompleteEnabled());
		ac.setAutoActivationEnabled(isAutoActivationEnabled());
		ac.setAutoActivationDelay(getAutoActivationDelay());
		ac.setParameterAssistanceEnabled(isParameterAssistanceEnabled());
		ac.setShowDescWindow(getShowDescWindow());
		ac.install(textArea);
		installImpl(textArea, ac);

		textArea.setToolTipSupplier(p);

		Listener listener = new Listener(textArea);
		textArea.putClientProperty(PROPERTY_LISTENER, listener);

		// JavaParser parser = new JavaParser(textArea);
		// textArea.putClientProperty(PROPERTY_LANGUAGE_PARSER, parser);
		// textArea.addParser(parser);
		textArea.setToolTipSupplier(p);

		if (textArea instanceof FMLRSyntaxTextArea) {
			FMLEditorParser parser = ((FMLRSyntaxTextArea) textArea).getParser();
			Info info = new Info(p, parser);
			parserToInfoMap.put(parser, info);
		}

		installKeyboardShortcuts(textArea);

	}

	/**
	 * Installs extra keyboard shortcuts supported by this language support.
	 *
	 * @param textArea
	 *            The text area to install the shortcuts into.
	 */
	private void installKeyboardShortcuts(RSyntaxTextArea textArea) {

		InputMap im = textArea.getInputMap();
		ActionMap am = textArea.getActionMap();
		int c = textArea.getToolkit().getMenuShortcutKeyMask();
		int shift = InputEvent.SHIFT_DOWN_MASK;

		im.put(KeyStroke.getKeyStroke(KeyEvent.VK_O, c | shift), "GoToType");
		am.put("GoToType", new GoToMemberAction(/*JavaOutlineTree.class*/null));

	}

	@Override
	public void uninstall(RSyntaxTextArea textArea) {

		uninstallImpl(textArea);

		FMLEditorParser parser = getParser(textArea);
		Info info = parserToInfoMap.remove(parser);
		if (info != null) { // Should always be true
			parser.getPropertyChangeSupport().removePropertyChangeListener(FMLEditorParser.PROPERTY_COMPILATION_UNIT, info);
		}
		textArea.removeParser(parser);
		textArea.putClientProperty(PROPERTY_LANGUAGE_PARSER, null);
		textArea.setToolTipSupplier(null);

		Object listener = textArea.getClientProperty(PROPERTY_LISTENER);
		if (listener instanceof Listener) { // Should always be true
			((Listener) listener).uninstall();
			textArea.putClientProperty(PROPERTY_LISTENER, null);
		}

		uninstallKeyboardShortcuts(textArea);

	}

	/**
	 * Uninstalls any keyboard shortcuts specific to this language support.
	 *
	 * @param textArea
	 *            The text area to uninstall the actions from.
	 */
	private void uninstallKeyboardShortcuts(RSyntaxTextArea textArea) {

		InputMap im = textArea.getInputMap();
		ActionMap am = textArea.getActionMap();
		int c = textArea.getToolkit().getMenuShortcutKeyMask();
		int shift = InputEvent.SHIFT_DOWN_MASK;

		im.remove(KeyStroke.getKeyStroke(KeyEvent.VK_O, c | shift));
		am.remove("GoToType");

	}

	/**
	 * Manages information about the parsing/auto-completion for a single text area. Unlike many simpler language supports,
	 * <tt>FMLLanguageSupport</tt> cannot share any information amongst instances of <tt>RSyntaxTextArea</tt>.
	 */
	private static class Info implements PropertyChangeListener {

		private FMLCompletionProvider provider;

		Info(FMLCompletionProvider provider, FMLEditorParser parser) {
			this.provider = provider;
			parser.getPropertyChangeSupport().addPropertyChangeListener(FMLEditorParser.PROPERTY_COMPILATION_UNIT, this);
		}

		/**
		 * Called when a text area is re-parsed.
		 *
		 * @param e
		 *            The event.
		 */
		@Override
		public void propertyChange(PropertyChangeEvent e) {

			String name = e.getPropertyName();

			if (FMLEditorParser.PROPERTY_COMPILATION_UNIT.equals(name)) {
				FMLCompilationUnit cu = (FMLCompilationUnit) e.getNewValue();
				// structureTree.update(file, cu);
				// updateTable();
				provider.setCompilationUnit(cu);
			}

		}

	}

	/**
	 * A hack of <tt>AutoCompletion</tt> that forces the <tt>FMLEditorParser</tt> to re-parse the document when the user presses ctrl+space.
	 */
	private class FMLAutoCompletion extends AutoCompletion {

		private RSyntaxTextArea textArea;

		FMLAutoCompletion(FMLCompletionProvider provider, RSyntaxTextArea textArea) {
			super(provider);
			this.textArea = textArea;
		}

		/** A proposal may also write elsewhere than at the caret (the import of a class): the two are one edit, undone at once */
		@Override
		protected void insertCompletion(Completion c, boolean typedParamListStartChar) {

			FMLCompletion proposal = c instanceof EngineCompletion engine && !engine.getProposal().additionalEdits().isEmpty()
					? engine.getProposal()
					: null;
			if (proposal == null) {
				super.insertCompletion(c, typedParamListStartChar);
				return;
			}
			textArea.beginAtomicEdit();
			try {
				super.insertCompletion(c, typedParamListStartChar);
				EngineCompletions.applyAdditionalEdits(textArea.getDocument(), proposal);
			} finally {
				textArea.endAtomicEdit();
			}

		}

		@Override
		protected int refreshPopupWindow() {
			// Force the parser to re-parse
			FMLEditorParser parser = getParser(textArea);
			RSyntaxDocument doc = (RSyntaxDocument) textArea.getDocument();
			String style = textArea.getSyntaxEditingStyle();
			parser.parse(doc, style);
			return super.refreshPopupWindow();
		}

	}

	/**
	 * Listens for various events in a text area editing FML (in particular, caret events, so we can track the "active" code block).
	 */
	private class Listener implements CaretListener, ActionListener {

		private RSyntaxTextArea textArea;
		private Timer t;

		Listener(RSyntaxTextArea textArea) {
			this.textArea = textArea;
			textArea.addCaretListener(this);
			t = new Timer(650, this);
			t.setRepeats(false);
		}

		@Override
		public void actionPerformed(ActionEvent e) {

			FMLEditorParser parser = getParser(textArea);
			if (parser == null) {
				return; // Shouldn't happen
			}

			FMLCompilationUnit cu = parser.getCompilationUnit();

			// Highlight the line range of the behaviour or concept being edited in the gutter.
			if (cu != null) { // Should always be true
				FMLCompilationUnitNode cuNode = (FMLCompilationUnitNode) cu.getPrettyPrintDelegate();
				if (cuNode == null) {
					return;
				}
				RawSourceFragment fragment = null;
				FMLObjectNode<?, ?, ?> focusedObjectNode = cuNode.getFMLObjectNodeAtLocation(textArea.getCaretLineNumber() + 1,
						textArea.getCaretOffsetFromLineStart(), FlexoBehaviour.class);
				if (focusedObjectNode == null) {
					// Try a concept ?
					focusedObjectNode = cuNode.getFMLObjectNodeAtLocation(textArea.getCaretLineNumber() + 1,
							textArea.getCaretOffsetFromLineStart(), FlexoConcept.class);
				}
				if (focusedObjectNode != null) {
					fragment = focusedObjectNode.getFragment();
				}
				if (fragment != null) {
					textArea.setActiveLineRange(fragment.getStartPosition().getLine(), fragment.getEndPosition().getLine());
				}
				else {
					textArea.setActiveLineRange(-1, -1);
				}
			}
		}

		@Override
		public void caretUpdate(CaretEvent e) {
			t.restart();
		}

		/**
		 * Should be called whenever FML language support is removed from a text area.
		 */
		public void uninstall() {
			textArea.removeCaretListener(this);
		}

	}

}
