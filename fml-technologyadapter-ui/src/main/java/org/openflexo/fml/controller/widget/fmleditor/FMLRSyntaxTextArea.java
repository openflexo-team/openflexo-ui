package org.openflexo.fml.controller.widget.fmleditor;

import java.awt.Component;
import java.awt.Point;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.Icon;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;

import org.openflexo.icon.IconLibrary;
import org.openflexo.localization.FlexoLocalization;
import org.openflexo.localization.LocalizedSwing;
import org.openflexo.view.menu.FocusedEditCommands;

import org.fife.rsta.ac.LanguageSupport;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextAreaEditorKit;
import org.fife.ui.rsyntaxtextarea.parser.ParserNotice;
import org.fife.ui.rtextarea.RTextArea;
import org.fife.ui.rtextarea.RTextAreaUI;

/**
 * Specialization of RSyntaxTextArea with a specialized UI
 * 
 * Also implements the binding with the {@link FMLEditorParser} and management of parsing life-cycle
 *
 */
public class FMLRSyntaxTextArea extends RSyntaxTextArea implements DocumentListener, FocusedEditCommands {

	private final FMLEditor editor;
	private FMLEditorParser parser;

	public FMLRSyntaxTextArea(FMLEditor editor) {
		super();
		this.editor = editor;
		getDocument().addDocumentListener(this);
		getInputMap().put(REINDENT_KEY_STROKE, REINDENT);
		getActionMap().put(REINDENT, getReindentAction());
		getInputMap().put(TOGGLE_COMMENT_KEY_STROKE, TOGGLE_COMMENT);
		getInputMap().put(TOGGLE_COMMENT_SLASH_KEY_STROKE, TOGGLE_COMMENT);
		getActionMap().put(TOGGLE_COMMENT, getToggleCommentAction());
		addFocusListener(new FocusListener() {
			@Override
			public void focusGained(FocusEvent e) {
				// System.out.println("FMLRSyntaxTextArea gains focus");
			}

			@Override
			public void focusLost(FocusEvent e) {
				// System.out.println("FMLRSyntaxTextArea looses focus");
				// unregisterParser();
			}
		});
	}

	private static final String REINDENT = "reindent";

	/**
	 * Cmd+Shift+F on macOS, Ctrl+Shift+F elsewhere: "Format" of Eclipse. (Cmd+I is the shortcut of the inspector in the application.)
	 */
	static final KeyStroke REINDENT_KEY_STROKE = KeyStroke.getKeyStroke(KeyEvent.VK_F,
			Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.SHIFT_DOWN_MASK);

	private Action reindentAction;

	/** Re-indent the selection, or the whole text when nothing is selected */
	private Action getReindentAction() {
		if (reindentAction == null) {
			reindentAction = new AbstractAction(FMLEditorLocalization.locales().localizedForKey(REINDENT)) {
				@Override
				public void actionPerformed(ActionEvent e) {
					editor.reindent();
				}
			};
			reindentAction.putValue(Action.ACCELERATOR_KEY, REINDENT_KEY_STROKE);
		}
		return reindentAction;
	}

	private static final String TOGGLE_COMMENT = "toggle_comment";

	/**
	 * Cmd+7 on macOS, Ctrl+7 elsewhere (UI-F-3): the key of Eclipse for keyboards where '/' needs Shift (AZERTY, QWERTZ), where the
	 * Cmd+/ of RSyntaxTextArea never fires because Java does not see a '/' key. Shown in the menu.
	 */
	static final KeyStroke TOGGLE_COMMENT_KEY_STROKE = KeyStroke.getKeyStroke(KeyEvent.VK_7,
			Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx());

	/**
	 * Cmd+/ on macOS, Ctrl+/ elsewhere, for the keyboards that have a '/' key (QWERTY). RSyntaxTextArea binds it on macOS and Windows
	 * only: it is bound here on every system
	 */
	static final KeyStroke TOGGLE_COMMENT_SLASH_KEY_STROKE = KeyStroke.getKeyStroke(KeyEvent.VK_SLASH,
			Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx());

	private Action toggleCommentAction;

	/**
	 * Comment the selected lines (or the line of the caret) with the line comment of the FML, or uncomment them when they all are
	 * commented: the action of RSyntaxTextArea, run on this text area whatever the source of the event (a menu item)
	 */
	Action getToggleCommentAction() {
		if (toggleCommentAction == null) {
			Action toggle = new RSyntaxTextAreaEditorKit.ToggleCommentAction();
			toggleCommentAction = new AbstractAction(FMLEditorLocalization.locales().localizedForKey(TOGGLE_COMMENT)) {
				@Override
				public void actionPerformed(ActionEvent e) {
					toggle.actionPerformed(new ActionEvent(FMLRSyntaxTextArea.this, ActionEvent.ACTION_PERFORMED, TOGGLE_COMMENT));
				}
			};
			toggleCommentAction.putValue(Action.ACCELERATOR_KEY, TOGGLE_COMMENT_KEY_STROKE);
		}
		return toggleCommentAction;
	}

	/**
	 * The menu of the text area: its text commands (undo, clipboard, select all), folding and re-indent. It is built once; the FML part,
	 * which depends on the place clicked, is put in front of it each time it is shown (see {@link #configurePopupMenu(JPopupMenu)})
	 */
	@Override
	protected JPopupMenu createPopupMenu() {
		JPopupMenu popup = super.createPopupMenu();
		popup.addSeparator();
		popup.add(LocalizedSwing.bind(new JMenuItem(getReindentAction()), FMLEditorLocalization.locales(), REINDENT));
		popup.add(LocalizedSwing.bind(new JMenuItem(getToggleCommentAction()), FMLEditorLocalization.locales(), TOGGLE_COMMENT));
		return popup;
	}

	/**
	 * The items of the text commands look like those of the FML commands in the other menus (UI-F-6): same label (from the dictionary of
	 * the platform), icon and shortcut. RSyntaxTextArea removes their shortcuts and has its own labels. The shortcut is only shown: the
	 * key is handled by the text area, as before.
	 */
	@Override
	protected JMenuItem createPopupMenuItem(Action a) {
		String key = null;
		Icon icon = null;
		KeyStroke shortcut = null;
		int menuMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
		if (a == RTextArea.getAction(RTextArea.UNDO_ACTION)) {
			key = "undo";
			icon = IconLibrary.UNDO_ICON;
			shortcut = KeyStroke.getKeyStroke(KeyEvent.VK_Z, menuMask);
		}
		else if (a == RTextArea.getAction(RTextArea.REDO_ACTION)) {
			key = "redo";
			icon = IconLibrary.REDO_ICON;
			shortcut = KeyStroke.getKeyStroke(KeyEvent.VK_Y, menuMask);
		}
		else if (a == RTextArea.getAction(RTextArea.CUT_ACTION)) {
			key = "cut";
			icon = IconLibrary.CUT_ICON;
			shortcut = KeyStroke.getKeyStroke(KeyEvent.VK_X, menuMask);
		}
		else if (a == RTextArea.getAction(RTextArea.COPY_ACTION)) {
			key = "copy";
			icon = IconLibrary.COPY_ICON;
			shortcut = KeyStroke.getKeyStroke(KeyEvent.VK_C, menuMask);
		}
		else if (a == RTextArea.getAction(RTextArea.PASTE_ACTION)) {
			key = "paste";
			icon = IconLibrary.PASTE_ICON;
			shortcut = KeyStroke.getKeyStroke(KeyEvent.VK_V, menuMask);
		}
		else if (a == RTextArea.getAction(RTextArea.DELETE_ACTION)) {
			key = "delete";
			icon = IconLibrary.DELETE_ICON;
			shortcut = KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0);
		}
		else if (a == RTextArea.getAction(RTextArea.SELECT_ALL_ACTION)) {
			key = "select_all";
			shortcut = KeyStroke.getKeyStroke(KeyEvent.VK_A, menuMask);
		}
		if (key == null) {
			return super.createPopupMenuItem(a);
		}
		JMenuItem item = new JMenuItem(a) {
			@Override
			public void setToolTipText(String text) {
				// Ignored, as RSyntaxTextArea does: the actions set it when their text changes
			}

			@Override
			protected void actionPropertyChanged(Action action, String propertyName) {
				// The label is the one of the platform: the action renames itself ("Undo typing"), the item keeps its label
				if (!Action.NAME.equals(propertyName) && !Action.ACCELERATOR_KEY.equals(propertyName)
						&& !Action.SMALL_ICON.equals(propertyName)) {
					super.actionPropertyChanged(action, propertyName);
				}
			}
		};
		item.setIcon(icon);
		item.setAccelerator(shortcut);
		// bind() only makes the item follow the language: its text is set here
		item.setText(FlexoLocalization.getMainLocalizer().localizedForKey(key));
		return LocalizedSwing.bind(item, FlexoLocalization.getMainLocalizer(), key);
	}

	/** The items of the FML part of the menu, put in front of it the last time it was shown */
	private final List<Component> fmlMenuItems = new ArrayList<>();

	/**
	 * One menu for the text and for the FML (UI-F-6): the actions of the FML object at the place clicked, its enclosing objects as
	 * submenus, then the text commands. A click outside the selection first moves the caret there, as in any IDE.
	 */
	@Override
	protected void configurePopupMenu(JPopupMenu popupMenu) {
		for (Component item : fmlMenuItems) {
			popupMenu.remove(item);
		}
		fmlMenuItems.clear();
		JPopupMenu fmlMenu = editor.makeFMLMenu(placeOfPopup());
		if (fmlMenu != null) {
			int index = 0;
			for (Component item : fmlMenu.getComponents()) {
				popupMenu.insert(item, index++);
				fmlMenuItems.add(item);
			}
			JPopupMenu.Separator separator = new JPopupMenu.Separator();
			popupMenu.insert(separator, index);
			fmlMenuItems.add(separator);
		}
		super.configurePopupMenu(popupMenu);
	}

	/**
	 * The position in the text that the menu is about: the one under the mouse, where the caret goes unless it is inside the selection;
	 * the caret when the menu is opened from the keyboard
	 */
	int placeOfPopup() {
		Point mouse = getMousePosition();
		if (mouse == null) {
			return getCaretPosition();
		}
		int offset = viewToModel2D(mouse);
		if (offset < 0) {
			return getCaretPosition();
		}
		if (offset < getSelectionStart() || offset > getSelectionEnd()) {
			setCaretPosition(offset);
		}
		return offset;
	}

	public FMLEditor getEditor() {
		return editor;
	}

	/**
	 * While the text has the focus, the Edit menu of the application acts on the text (UI-F-6): its undo history (which also holds the
	 * changes made to the model elsewhere, printed into the text) and the text clipboard
	 */
	// The undo and redo actions of RSyntaxTextArea are shared by every text area, their state is the one of the text area that updated
	// it last: the Edit menu reads the undo history of this one
	private final Action undoCommand = new AbstractAction() {
		@Override
		public boolean isEnabled() {
			return isEditable() && canUndo();
		}

		@Override
		public void actionPerformed(ActionEvent e) {
			undoLastAction();
		}
	};

	private final Action redoCommand = new AbstractAction() {
		@Override
		public boolean isEnabled() {
			return isEditable() && canRedo();
		}

		@Override
		public void actionPerformed(ActionEvent e) {
			redoLastAction();
		}
	};

	@Override
	public Action getEditCommand(Command command) {
		switch (command) {
			case UNDO:
				return undoCommand;
			case REDO:
				return redoCommand;
			case CUT:
				return RTextArea.getAction(RTextArea.CUT_ACTION);
			case COPY:
				return RTextArea.getAction(RTextArea.COPY_ACTION);
			case PASTE:
				return RTextArea.getAction(RTextArea.PASTE_ACTION);
			case SELECT_ALL:
				return RTextArea.getAction(RTextArea.SELECT_ALL_ACTION);
			default:
				return null;
		}
	}

	/**
	 * Returns the a real UI to install on this text area.
	 *
	 * @return The UI.
	 */
	@Override
	protected RTextAreaUI createRTextAreaUI() {
		return new FMLRSyntaxTextAreaUI(this);
	}

	public FMLEditorParser getParser() {
		return parser;
	}

	public void setParser(FMLEditorParser parser) {
		this.parser = parser;
		putClientProperty(LanguageSupport.PROPERTY_LANGUAGE_PARSER, parser);
	}

	private void registerParser() {
		addParser(parser);
		// System.out.println("******************** PARSER ON " + getParserCount());
	}

	private void unregisterParser() {
		// System.out.println("******************** PARSER OFF " + getParserCount());
		removeParser(parser);
	}

	private boolean documentModified = false;

	public boolean isDocumentModified() {
		return documentModified;
	}

	@Override
	public void insertUpdate(DocumentEvent e) {
		documentModified = true;
		if (!preventParsing)
			registerParser();
	}

	@Override
	public void removeUpdate(DocumentEvent e) {
		documentModified = true;
		if (!preventParsing)
			registerParser();
	}

	@Override
	public void changedUpdate(DocumentEvent e) {
		documentModified = true;
		if (!preventParsing)
			registerParser();
	}

	/**
	 * Sets the text of this {@link FMLRSyntaxTextArea}
	 * 
	 * Note that this text will be parsed by {@link FMLEditorParser}. If you don't want that parser processes this, use
	 * {@link #setTextNoParsingAnalysis(String)} method
	 */
	@Override
	public void setText(String t) {
		super.setText(t);
	}

	private boolean preventParsing = false;

	/**
	 * Update the text of this {@link FMLRSyntaxTextArea} while preventing a new parsing
	 * 
	 * @param t
	 */
	public void setTextNoParsingAnalysis(String t) {
		unregisterParser();
		preventParsing = true;
		super.setText(t);
		preventParsing = false;
	}

	/**
	 * Replace the text of this {@link FMLRSyntaxTextArea} by <code>t</code> while preventing a new parsing, changing only what differs: the
	 * common beginning and end are kept, so are the folds, the caret and the view outside the change, and the change is a single step of the
	 * undo history of the text (UI-F-6)
	 */
	public void replaceTextNoParsingAnalysis(String t) {
		String current = getText();
		int[] change = changedRange(current, t);
		if (change == null) {
			return;
		}
		unregisterParser();
		preventParsing = true;
		beginAtomicEdit();
		try {
			getDocument().remove(change[0], change[1]);
			getDocument().insertString(change[0], t.substring(change[0], change[0] + change[2]), null);
		} catch (BadLocationException e) {
			// Cannot happen: the range comes from the text itself
			super.setText(t);
		} finally {
			endAtomicEdit();
			preventParsing = false;
		}
	}

	/**
	 * What changes from <code>before</code> to <code>after</code>: the start of the change, the length removed from <code>before</code>
	 * and the length inserted from <code>after</code>; null when they are equal
	 */
	static int[] changedRange(String before, String after) {
		if (before.equals(after)) {
			return null;
		}
		int max = Math.min(before.length(), after.length());
		int prefix = 0;
		while (prefix < max && before.charAt(prefix) == after.charAt(prefix)) {
			prefix++;
		}
		int suffix = 0;
		while (suffix < max - prefix && before.charAt(before.length() - 1 - suffix) == after.charAt(after.length() - 1 - suffix)) {
			suffix++;
		}
		return new int[] { prefix, before.length() - prefix - suffix, after.length() - prefix - suffix };
	}

	@Override
	public List<ParserNotice> getParserNotices() {
		if (parser != null) {
			return parser.getParserNotices();
		}
		return super.getParserNotices();
	}

}
