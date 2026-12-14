/**
 * 
 * Copyright (c) 2020, Openflexo
 * 
 * This file is part of Fml-technologyadapter-ui, a component of the software infrastructure 
 * developed at Openflexo.
 * 
 * 
 * Openflexo is dual-licensed under the European Union Public License (EUPL, either 
 * version 1.1 of the License, or any later version ), which is available at 
 * https://joinup.ec.europa.eu/software/page/eupl/licence-eupl
 * and the GNU General Public License (GPL, either version 3 of the License, or any 
 * later version), which is available at http://www.gnu.org/licenses/gpl.html .
 * 
 * You can redistribute it and/or modify under the terms of either of these licenses
 * 
 * If you choose to redistribute it and/or modify under the terms of the GNU GPL, you
 * must include the following additional permission.
 *
 *          Additional permission under GNU GPL version 3 section 7
 *
 *          If you modify this Program, or any covered work, by linking or 
 *          combining it with software containing parts covered by the terms 
 *          of EPL 1.0, the licensors of this Program grant you additional permission
 *          to convey the resulting work. * 
 * 
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY 
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A 
 * PARTICULAR PURPOSE. 
 *
 * See http://www.openflexo.org/license.html for details.
 * 
 * 
 * Please contact Openflexo (openflexo-contacts@openflexo.org)
 * or visit www.openflexo.org if you need additional information.
 * 
 */

package org.openflexo.fml.controller.widget.fmleditor;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.File;
import java.io.FileNotFoundException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.event.CaretEvent;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultCaret;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Highlighter;
import javax.swing.text.Highlighter.HighlightPainter;

import org.fife.rsta.ac.LanguageSupportFactory;
import org.fife.ui.rsyntaxtextarea.AbstractTokenMakerFactory;
import org.fife.ui.rsyntaxtextarea.ErrorStrip;
import org.fife.ui.rsyntaxtextarea.RSyntaxDocument;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.TokenMakerFactory;
import org.fife.ui.rsyntaxtextarea.parser.ParserNotice;
import org.fife.ui.rtextarea.Gutter;
import org.fife.ui.rtextarea.RTextScrollPane;
import org.openflexo.p2pp.RawSource.RawSourceFragment;
import org.openflexo.fml.controller.FMLPreferences;
import org.openflexo.fml.controller.FMLTechnologyAdapterController;
import org.openflexo.fml.controller.theme.FMLEditorTheme;
import org.openflexo.fml.controller.theme.FMLThemeLibrary;
import org.openflexo.pamela.exceptions.ModelDefinitionException;
import org.openflexo.toolbox.FileUtils;
import org.openflexo.fml.controller.widget.FIBCompilationUnitDetailedBrowser;
import org.openflexo.fml.controller.widget.FMLValidationPanel;
import org.openflexo.fml.rstasupport.FMLLanguageSupport;
import org.openflexo.foundation.OpenflexoRuntimeException;
import org.openflexo.foundation.FlexoEditingContext;
import org.openflexo.foundation.FlexoObject;
import org.openflexo.foundation.action.FlexoActionFactory;
import org.openflexo.foundation.FlexoServiceManager;
import org.openflexo.foundation.fml.FMLCompilationUnit;
import org.openflexo.foundation.fml.FMLModelFactory;
import org.openflexo.foundation.fml.FMLObject;
import org.openflexo.foundation.fml.FMLPrettyPrintable;
import org.openflexo.foundation.fml.FMLTechnologyAdapter;
import org.openflexo.foundation.fml.FMLValidationReport;
import org.openflexo.foundation.fml.FlexoBehaviour;
import org.openflexo.foundation.fml.FlexoConcept;
import org.openflexo.foundation.fml.FlexoProperty;
import org.openflexo.foundation.fml.VirtualModel;
import org.openflexo.foundation.fml.md.FMLMetaData;
import org.openflexo.foundation.fml.parser.FMLObjectNode;
import org.openflexo.foundation.fml.parser.fmlnodes.FMLCompilationUnitNode;
import org.openflexo.p2pp.P2PPNode;
import org.openflexo.p2pp.Reindenter;
import org.openflexo.p2pp.Reindenter.RowIndentation;
import org.openflexo.foundation.fml.rm.CompilationUnitResource;
import org.openflexo.foundation.resource.ResourceLoadingCancelledException;
import org.openflexo.foundation.technologyadapter.TechnologyAdapterService;
import org.openflexo.localization.LocalizedDelegate;
import org.openflexo.swing.layout.JXMultiSplitPane;
import org.openflexo.swing.layout.JXMultiSplitPane.DividerPainter;
import org.openflexo.swing.layout.MultiSplitLayout;
import org.openflexo.swing.layout.MultiSplitLayout.Divider;
import org.openflexo.swing.layout.MultiSplitLayout.Leaf;
import org.openflexo.swing.layout.MultiSplitLayout.Split;
import org.openflexo.swing.layout.MultiSplitLayoutFactory;
import org.openflexo.selection.ContextualMenuManager;
import org.openflexo.selection.ContextualMenuManager.MenuFilter;
import org.openflexo.selection.SelectionManager;
import org.openflexo.view.controller.FlexoController;
import org.openflexo.view.controller.action.MenuItemAction;
import org.openflexo.view.controller.TechnologyAdapterControllerService;

/**
 * Widget allowing to edit a {@link FMLCompilationUnit} using FML textual syntax
 * 
 * This widget is build with a {@link FMLRSyntaxTextArea} presenting source code, and is augmented with a browser, a validation panel, and
 * search features
 * 
 * @author sguerin
 * 
 */
@SuppressWarnings("serial")
public class FMLEditor extends JPanel implements PropertyChangeListener, HyperlinkListener {

	static final Logger logger = Logger.getLogger(FMLEditor.class.getPackage().getName());

	static {
		AbstractTokenMakerFactory atmf = (AbstractTokenMakerFactory) TokenMakerFactory.getDefaultInstance();
		atmf.putMapping(FMLLanguageSupport.SYNTAX_STYLE_FML, "org.openflexo.fml.controller.view.FMLTokenMaker");
	}

	private final CompilationUnitResource fmlResource;

	private FMLRSyntaxTextArea textArea;
	private RTextScrollPane scrollPane;
	// Vertical band at left where errors are shown
	private Gutter gutter;
	// Vertical band at right where errors are shown
	private ErrorStrip errorStrip;
	private TextFinderPanel finderToolbar;

	private FMLEditorParser parser;

	private JXMultiSplitPane centerPanel;
	private MultiSplitLayout centerLayout;

	private FlexoController flexoController;

	FIBCompilationUnitDetailedBrowser browser;
	FMLValidationPanel validationPanel;

	public FMLEditor(CompilationUnitResource fmlResource, FlexoController flexoController) {
		super(new BorderLayout());

		this.flexoController = flexoController;

		Split<?> defaultLayout = getDefaultLayout();

		MultiSplitLayout centerLayout = new MultiSplitLayout(true, MSL_FACTORY);
		centerLayout.setLayoutMode(MultiSplitLayout.NO_MIN_SIZE_LAYOUT);
		centerLayout.setModel(defaultLayout);

		JXMultiSplitPane splitPanel = new JXMultiSplitPane(centerLayout);
		splitPanel.setDividerSize(DIVIDER_SIZE);
		splitPanel.setDividerPainter(new DividerPainter() {

			@Override
			protected void doPaint(Graphics2D g, Divider divider, int width, int height) {
				if (!divider.isVisible()) {
					return;
				}
				if (divider.isVertical()) {
					int x = (width - KNOB_SIZE) / 2;
					int y = (height - DIVIDER_KNOB_SIZE) / 2;
					for (int i = 0; i < 3; i++) {
						Graphics2D graph = (Graphics2D) g.create(x, y + i * (KNOB_SIZE + KNOB_SPACE), KNOB_SIZE + 1, KNOB_SIZE + 1);
						graph.setPaint(KNOB_PAINTER);
						graph.fillOval(0, 0, KNOB_SIZE, KNOB_SIZE);
					}
				}
				else {
					int x = (width - DIVIDER_KNOB_SIZE) / 2;
					int y = (height - KNOB_SIZE) / 2;
					for (int i = 0; i < 3; i++) {
						Graphics2D graph = (Graphics2D) g.create(x + i * (KNOB_SIZE + KNOB_SPACE), y, KNOB_SIZE + 1, KNOB_SIZE + 1);
						graph.setPaint(KNOB_PAINTER);
						graph.fillOval(0, 0, KNOB_SIZE, KNOB_SIZE);
					}
				}

			}
		});

		add(splitPanel, BorderLayout.CENTER);

		this.fmlResource = fmlResource;

		textArea = new FMLRSyntaxTextArea(this);
		textArea.setSyntaxEditingStyle(FMLLanguageSupport.SYNTAX_STYLE_FML);
		textArea.setCodeFoldingEnabled(true);

		textArea.setCaretPosition(0);
		textArea.addHyperlinkListener(this);
		textArea.requestFocusInWindow();
		textArea.setMarkOccurrences(true);
		textArea.setCodeFoldingEnabled(true);
		textArea.setTabsEmulated(true);
		textArea.setTabSize(3);

		textArea.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (e.getClickCount() == 1) {
					clearHighlights();
				}
				// Double-click generates a bad user experience
				if (e.getClickCount() == 3) {
					// System.out.println("Open the browser at the right position !!!");
					// System.out.println("Position: " + textArea.getCaretPosition());
					// System.out.println("Line number: " + textArea.getCaretLineNumber());
					// System.out.println("Offset: " + textArea.getCaretOffsetFromLineStart());
					FMLCompilationUnit cu = fmlResource.getCompilationUnit();
					FMLCompilationUnitNode cuNode = (FMLCompilationUnitNode) cu.getPrettyPrintDelegate();
					// System.out.println("cuNode=" + cuNode);

					if (cuNode != null) {
						FMLObject focusedObject = cuNode.getFMLObjectAtLocation(textArea.getCaretLineNumber() + 1,
								textArea.getCaretOffsetFromLineStart());
						logger.info("select and focus object = " + focusedObject);
						browser.makeVisible(focusedObject);
					}
				}
			}
		});

		// The object under the caret becomes the selection, once the caret stops moving (UI-F-6)
		textArea.addCaretListener((CaretEvent e) -> {
			// Only the moves of the user: not those of a text printed from the model
			if (!deleted && !updatingFMLAsText) {
				caretSelectionTimer.restart();
			}
		});

		applyActiveTheme();
		FMLPreferences fmlPreferences = getFMLPreferences();
		if (fmlPreferences != null) {
			fmlPreferences.getPropertyChangeSupport().addPropertyChangeListener(themeListener);
		}

		try {
			fmlResource.loadResourceData();
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (ResourceLoadingCancelledException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (OpenflexoRuntimeException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

		highlighter = textArea.getHighlighter();
		painter = new DefaultHighlighter.DefaultHighlightPainter(new Color(206, 235, 255));

		// textArea.setText(fmlResource.getLoadedResourceData().getFMLPrettyPrint());

		fmlResource.getLoadedResourceData().getPropertyChangeSupport().addPropertyChangeListener(this);

		JPanel editorPanel = new JPanel();
		editorPanel.setLayout(new BorderLayout());

		scrollPane = new RTextScrollPane(textArea);
		((RSyntaxTextArea) scrollPane.getTextArea()).setSyntaxEditingStyle(FMLLanguageSupport.SYNTAX_STYLE_FML);
		editorPanel.add(scrollPane, BorderLayout.CENTER);

		finderToolbar = new TextFinderPanel(this);
		editorPanel.add(finderToolbar, BorderLayout.SOUTH);

		gutter = scrollPane.getGutter();
		// gutter.setBookmarkIcon(new ImageIcon("bookmark.png"));
		// gutter.setBookmarkIcon(IconLibrary.FIXABLE_ERROR_ICON);
		gutter.setBookmarkingEnabled(true);
		// gutter.setFoldIndicatorEnabled(true);
		// gutter.setFoldIcons(IconLibrary.NAVIGATION_BACKWARD_ICON, IconLibrary.NAVIGATION_FORWARD_ICON);

		errorStrip = new ErrorStrip(textArea);
		editorPanel.add(errorStrip, BorderLayout.LINE_END);

		splitPanel.add(editorPanel, LayoutPosition.CENTER.name());

		parser = new FMLEditorParser(this, fmlResource.getLoadedResourceData());
		textArea.setParser(parser);

		browser = new FIBCompilationUnitDetailedBrowser(fmlResource.getLoadedResourceData(), this, flexoController);
		splitPanel.add(browser, LayoutPosition.RIGHT.name());

		validationPanel = new FMLValidationPanel(getValidationReport(), this, flexoController);
		splitPanel.add(validationPanel, LayoutPosition.BOTTOM.name());

		LanguageSupportFactory.get().register(textArea);
		ToolTipManager.sharedInstance().registerComponent(textArea);

		// boolean requiresNewParsing = !fmlResource.getLoadedResourceData().getPrettyPrintDelegate().hasSource();

		// The text area is filled with the text the compilation unit was loaded from. When the unit was parsed from it and not changed
		// since, it is in sync with it and its notices are known (validation report of the loading, issues of the semantic analysis):
		// the parsing that the text area triggers is then skipped (it still runs, so that the text area displays these notices).
		// Otherwise it is a real one: a source that does not parse must show its error, a unit edited before the editor opens must be
		// validated again
		String fmlPrettyPrint = fmlResource.getRawSource();
		FMLCompilationUnit loadedUnit = fmlResource.getLoadedResourceData();
		if (!fmlResource.isUnparseable() && loadedUnit.getPrettyPrintDelegate() != null && loadedUnit.getPrettyPrintDelegate().hasSource()
				&& !loadedUnit.isModified()) {
			parser.skipParsingOfLoadedText();
		}
		textArea.setText(fmlPrettyPrint);
		// The compilation unit was loaded from this text: parsing it again is not an edition (see TextUpdate)
		lastParsedText = textArea.getText();

		boolean requiresNewParsing = fmlResource.getLoadedResourceData().getPrettyPrintDelegate() != null
				&& (!fmlResource.getLoadedResourceData().getPrettyPrintDelegate().hasSource());
		if (requiresNewParsing) {
			// Special case for a FML which wasn't deserialized from text and not having textual FML representation
			// Force parsing now
			logger.info("No initial textual FML, reparse it now");
			parseImmediately();

			SwingUtilities.invokeLater(new Runnable() {

				@Override
				public void run() {
					textArea.setText(fmlPrettyPrint);
				}
			});
		}

	}

	public void delete() {
		FMLPreferences fmlPreferences = getFMLPreferences();
		if (fmlPreferences != null) {
			fmlPreferences.getPropertyChangeSupport().removePropertyChangeListener(themeListener);
		}
		// A closed editor no longer follows the model: it would print and parse its text after each model edit (UI-D-9)
		deleted = true;
		modelTextParsingTimer.stop();
		caretSelectionTimer.stop();
		if (fmlResource.isLoaded()) {
			fmlResource.getLoadedResourceData().getPropertyChangeSupport().removePropertyChangeListener(this);
		}
		textArea.setParser(null);
		LanguageSupportFactory.get().unregister(textArea);
		ToolTipManager.sharedInstance().unregisterComponent(textArea);
		logger.warning("delete() not fully implemented for FMLEditor");
	}

	private FMLPreferences getFMLPreferences() {
		if (flexoController != null && flexoController.getApplicationContext() != null
				&& flexoController.getApplicationContext().getPreferencesService() != null) {
			return flexoController.getApplicationContext().getPreferencesService().getPreferences(FMLPreferences.class);
		}
		return null;
	}

	/** Colours the text with the active theme of the preferences, or with the default theme when there are no preferences */
	private void applyActiveTheme() {
		FMLPreferences fmlPreferences = getFMLPreferences();
		FMLEditorTheme theme = fmlPreferences != null ? fmlPreferences.getActiveTheme() : null;
		if (theme == null) {
			try {
				theme = new FMLThemeLibrary(new File(FileUtils.getApplicationDataDirectory(), "FMLThemes")).getDefaultTheme();
			} catch (ModelDefinitionException e) {
				logger.log(Level.SEVERE, "Cannot build the FML themes model", e);
				return;
			}
		}
		theme.applyTo(textArea);
	}

	// The user has applied the preferences: every editor takes the theme that they chose
	private final PropertyChangeListener themeListener = new PropertyChangeListener() {
		@Override
		public void propertyChange(PropertyChangeEvent evt) {
			if (FMLPreferences.ACTIVE_THEME.equals(evt.getPropertyName())) {
				SwingUtilities.invokeLater(() -> applyActiveTheme());
			}
		}
	};

	public CompilationUnitResource getFMLResource() {
		return fmlResource;
	}

	public FlexoServiceManager getServiceManager() {
		if (fmlResource != null) {
			return fmlResource.getServiceManager();
		}
		if (flexoController != null) {
			return flexoController.getApplicationContext();
		}
		return null;
	}

	public LocalizedDelegate getFlexoLocalizer() {
		if (getServiceManager() != null) {
			return getServiceManager().getLocalizationService().getFlexoLocalizer();
		}
		return null;
	}

	public LocalizedDelegate getFMLLocalizer() {
		if (getFMLTechnologyAdapterController() != null) {
			getFMLTechnologyAdapterController().getLocales();
		}
		return null;
	}

	public Gutter getGutter() {
		return gutter;
	}

	public FMLModelFactory getFactory() {
		return fmlResource.getFactory();
	}

	public FMLRSyntaxTextArea getTextArea() {
		return textArea;
	}

	/** The controller of the application, null when the editor is used alone (tests) */
	public FlexoController getFlexoController() {
		return flexoController;
	}

	/** The selection manager of the application, null when the editor is used alone */
	SelectionManager getSelectionManager() {
		return flexoController != null ? flexoController.getSelectionManager() : null;
	}

	/** True when the text is the one the compilation unit was last in sync with */
	public boolean isTextInSyncWithModel() {
		return textArea.getText().equals(lastParsedText);
	}

	/**
	 * True when the objects of the compilation unit are located in the text displayed: the text is the last one parsed. A text printed
	 * from the model is in sync with it, but its objects are only located in it once it is parsed (UI-D-9)
	 */
	public boolean areObjectsLocatedInText() {
		return textArea.getText().equals(locatedText);
	}

	/**
	 * What the position <code>offset</code> of the text designates (UI-F-6).
	 *
	 * @param parseIfNeeded
	 *            when the text was edited since its last parsing, parse it first (the objects are located by a parsing)
	 */
	public FMLTextContext getContextAt(int offset, boolean parseIfNeeded) {
		if (parseIfNeeded && !areObjectsLocatedInText() && parser != null && !deleted) {
			parseImmediately();
		}
		List<FMLObject> objects = new ArrayList<>();
		boolean valid = areObjectsLocatedInText();
		if (valid) {
			FMLCompilationUnit cu = fmlResource.getCompilationUnit();
			if (cu != null && cu.getPrettyPrintDelegate() instanceof FMLObjectNode) {
				try {
					int line = textArea.getLineOfOffset(offset);
					int col = offset - textArea.getLineStartOffset(line);
					for (FMLPrettyPrintable object : ((FMLObjectNode<?, ?, ?>) cu.getPrettyPrintDelegate()).getFMLObjectsAtLocation(line + 1,
							col)) {
						// An annotation (@URI, @Version...) designates the object it annotates
						if (!(object instanceof FMLMetaData)) {
							objects.add(object);
						}
					}
				} catch (BadLocationException e) {
					logger.warning("Unexpected " + e);
				}
				if (objects.isEmpty()) {
					// Before or after the text of the unit (leading comments, trailing blank lines): the unit is the context
					objects.add(cu);
				}
			}
		}
		return new FMLTextContext(offset, objects, valid);
	}

	/** Delay, in milliseconds, between the last move of the caret and the selection of the object under it */
	static final int CARET_SELECTION_DELAY = 300;

	private final Timer caretSelectionTimer = new Timer(CARET_SELECTION_DELAY, e -> selectObjectAtCaret());

	{
		caretSelectionTimer.setRepeats(false);
	}

	/** True while the selection follows the caret: the views showing the selection must not move the text */
	private boolean selectingFromCaret = false;

	/** True while the selection is set from the caret of this editor: the text must not be scrolled to the selected object */
	public boolean isSelectingFromCaret() {
		return selectingFromCaret;
	}

	/**
	 * Makes the object under the caret the selection of the application, so that the inspector follows the text. Nothing happens while the
	 * text holds edits not parsed yet: the objects are not located in it.
	 */
	void selectObjectAtCaret() {
		// The user works in the text: the selection made elsewhere (browser, diagram) is left alone
		if (deleted || !textArea.isFocusOwner() || !areObjectsLocatedInText()) {
			return;
		}
		selectObject(getContextAt(textArea.getCaretPosition(), false).getDesignatedObject());
	}

	/**
	 * The FML part of the contextual menu of the text at <code>offset</code> (UI-F-6): the actions of the object designated there, then one
	 * submenu per enclosing behaviour, concept and compilation unit. The text is parsed first when it was edited since; when it does not
	 * parse, a disabled item says so. The designated object becomes the selection, as for any contextual menu. Null when there is no
	 * application (the editor used alone) or nothing to show.
	 */
	JPopupMenu makeFMLMenu(int offset) {
		SelectionManager selectionManager = getSelectionManager();
		if (selectionManager == null || selectionManager.getContextualMenuManager() == null) {
			return null;
		}
		ContextualMenuManager menuManager = selectionManager.getContextualMenuManager();
		FMLTextContext context = getContextAt(offset, true);
		JPopupMenu menu = new JPopupMenu();
		if (!context.areLocationsValid()) {
			JMenuItem item = new JMenuItem(FMLEditorLocalization.locales().localizedForKey("fml_does_not_parse"));
			item.setEnabled(false);
			menu.add(item);
			return menu;
		}
		FMLObject designated = context.getDesignatedObject();
		selectObject(designated);
		MenuFilter noClipboardActions = clipboardActionsFilter();
		menuManager.addActionsTo(menu, designated, noClipboardActions);
		boolean separator = menu.getComponentCount() > 0;
		for (FMLObject enclosing : context.getEnclosingObjects()) {
			JMenu subMenu = menuManager.makeSubMenu(labelOf(enclosing), enclosing, noClipboardActions);
			if (subMenu != null) {
				if (separator) {
					menu.addSeparator();
					separator = false;
				}
				subMenu.setIcon(flexoController.iconForObject(enclosing));
				menu.add(subMenu);
			}
		}
		nameDeletions(menu.getComponents());
		return menu.getComponentCount() > 0 ? menu : null;
	}

	/**
	 * The text has its own Delete (the next character): an FML deletion says which object it deletes ("Delete Concept Book"), and does not
	 * show the Delete key, which deletes a character in the text
	 */
	private static void nameDeletions(Component[] items) {
		for (Component item : items) {
			if (item instanceof JMenu) {
				nameDeletions(((JMenu) item).getMenuComponents());
			}
			else if (item instanceof JMenuItem && ((JMenuItem) item).getAction() instanceof MenuItemAction) {
				MenuItemAction<?, ?, ?> action = (MenuItemAction<?, ?, ?>) ((JMenuItem) item).getAction();
				if (action.getActionFactory().getActionCategory() == FlexoActionFactory.DELETE_ACTION_TYPE
						&& action.getFocusedObject() instanceof FMLObject) {
					((JMenuItem) item).setText(FMLEditorLocalization.locales().localizedForKeyWithParams("delete_($0)",
							labelOf((FMLObject) action.getFocusedObject())));
					// Its shortcut (the Delete key) deletes the next character in the text: it is not shown here
					((JMenuItem) item).setAccelerator(null);
				}
			}
		}
	}

	/**
	 * In the text, copy, cut, paste and select all are those of the text (UI-F-6): the FML ones, which act on the selected objects, are
	 * not offered by the menu of the text. They stay in the menus of the browsers.
	 */
	private MenuFilter clipboardActionsFilter() {
		FlexoEditingContext editingContext = flexoController.getEditingContext();
		if (editingContext == null) {
			return null;
		}
		List<FlexoActionFactory<?, ?, ?>> excluded = Arrays.asList(editingContext.getCopyActionType(), editingContext.getCutActionType(),
				editingContext.getPasteActionType(), editingContext.getSelectAllActionType());
		return actionType -> !excluded.contains(actionType);
	}

	/** The text of the submenu of an enclosing object */
	static String labelOf(FMLObject object) {
		if (object instanceof FlexoBehaviour) {
			return FMLEditorLocalization.locales().localizedForKeyWithParams("behaviour_($0)", object.getName());
		}
		if (object instanceof VirtualModel) {
			return FMLEditorLocalization.locales().localizedForKeyWithParams("virtual_model_($0)", object.getName());
		}
		if (object instanceof FlexoConcept) {
			return FMLEditorLocalization.locales().localizedForKeyWithParams("concept_($0)", object.getName());
		}
		if (object instanceof FlexoProperty) {
			return FMLEditorLocalization.locales().localizedForKeyWithParams("property_($0)", object.getName());
		}
		if (object instanceof FMLCompilationUnit) {
			return FMLEditorLocalization.locales().localizedForKey("compilation_unit");
		}
		if (object.getName() != null) {
			return object.getName();
		}
		return object.getImplementedInterface() != null ? object.getImplementedInterface().getSimpleName() : object.toString();
	}

	/** Makes <code>object</code> the selection of the application, without scrolling the text to it */
	void selectObject(FlexoObject object) {
		SelectionManager selectionManager = getSelectionManager();
		if (selectionManager == null || object == null) {
			return;
		}
		selectingFromCaret = true;
		try {
			selectionManager.setSelectedObject(object);
		} finally {
			selectingFromCaret = false;
		}
	}

	public List<ParserNotice> getParserNotices(int line) {
		return parser.getParserNotices(line);
	}

	public FMLTechnologyAdapterController getFMLTechnologyAdapterController() {
		if (fmlResource != null) {
			TechnologyAdapterService taService = fmlResource.getServiceManager().getService(TechnologyAdapterService.class);
			TechnologyAdapterControllerService tacService = fmlResource.getServiceManager()
					.getService(TechnologyAdapterControllerService.class);
			FMLTechnologyAdapter fmlTA = taService.getTechnologyAdapter(FMLTechnologyAdapter.class);
			return tacService.getTechnologyAdapterController(fmlTA);
		}
		return null;
	}

	public FMLValidationReport getValidationReport() {
		if (parser != null) {
			return parser.getValidationReport();
		}
		return null;
	}

	@Override
	public void propertyChange(PropertyChangeEvent evt) {
		if (modelWillChange) {
			return;
		}
		if (evt.getPropertyName().equals("FMLPrettyPrint")) {

			// FML MAY have changed (this is not sure)
			// System.out.println("Received " + evt);
			if (SwingUtilities.isEventDispatchThread()) {
				updateFMLAsText();
			}
			else {
				if (!updateFMLAsTextRequested) {
					// We aggregate all the notifications to avoid to compute too many pretty-prints
					updateFMLAsTextRequested = true;
					SwingUtilities.invokeLater(new Runnable() {
						@Override
						public void run() {
							updateFMLAsText();
						}
					});
				}
			}
		}
	}

	private boolean updateFMLAsTextRequested = false;

	/**
	 * Where the caret goes once the text changed from <code>before</code> to <code>after</code>: unchanged when it was before the modified
	 * part, shifted when it was after, clamped in it
	 */
	static int adjustedCaretPosition(String before, String after, int caretPosition) {
		if (before == null || after == null) {
			return Math.min(caretPosition, after != null ? after.length() : 0);
		}
		int prefix = 0;
		int max = Math.min(before.length(), after.length());
		while (prefix < max && before.charAt(prefix) == after.charAt(prefix)) {
			prefix++;
		}
		int suffix = 0;
		while (suffix < max - prefix && before.charAt(before.length() - 1 - suffix) == after.charAt(after.length() - 1 - suffix)) {
			suffix++;
		}
		int returned = caretPosition;
		if (caretPosition >= before.length() - suffix) {
			returned = caretPosition + (after.length() - before.length());
		}
		return Math.max(0, Math.min(returned, after.length()));
	}

	public void parseImmediately() {
		// A parsing requested now is a real one
		parser.cancelSkippingOfLoadedText();
		parser.parse((RSyntaxDocument) textArea.getDocument(), textArea.getSyntaxEditingStyle());
	}

	/**
	 * The rows to re-indent, numbered from 1, both included: those of the selection, or every row when nothing is selected. A selection
	 * ending at the very start of a row does not take that row.
	 */
	static int[] rowsToReindent(String text, int selectionStart, int selectionEnd) {
		int rows = 1;
		for (int i = 0; i < text.length(); i++) {
			if (text.charAt(i) == '\n') {
				rows++;
			}
		}
		if (selectionStart == selectionEnd) {
			return new int[] { 1, rows };
		}
		int start = Math.max(0, Math.min(selectionStart, selectionEnd));
		int end = Math.min(text.length(), Math.max(selectionStart, selectionEnd));
		int from = 1 + count(text, start);
		int to = 1 + count(text, end);
		if (to > from && text.charAt(end - 1) == '\n') {
			to--;
		}
		return new int[] { from, to };
	}

	private static int count(String text, int end) {
		int n = 0;
		for (int i = 0; i < end; i++) {
			if (text.charAt(i) == '\n') {
				n++;
			}
		}
		return n;
	}

	/**
	 * Re-indent the rows of the selection, or the whole text when nothing is selected, from the structure of the FML (P2PP-F-1): only the
	 * leading whitespace of rows changes, with tabs, in a single edit that can be undone. The text is parsed into a unit of its own, so that
	 * the model is not touched (the parser of the editor then parses the edited text as after any edit). A text that does not parse cannot
	 * be re-indented: nothing changes.
	 */
	public void reindent() {
		String text = textArea.getText();
		FMLCompilationUnit parsed;
		try {
			parsed = parser.getFMLParser().parse(text, getFactory(), modelSlotClasses -> fmlResource.updateFMLModelFactory(modelSlotClasses),
					true);
		} catch (Exception e) {
			logger.info("Cannot re-indent FML that does not parse: " + e.getMessage());
			UIManager.getLookAndFeel().provideErrorFeedback(textArea);
			return;
		}
		if (!(parsed.getPrettyPrintDelegate() instanceof P2PPNode)) {
			UIManager.getLookAndFeel().provideErrorFeedback(textArea);
			return;
		}
		int[] rows = rowsToReindent(text, textArea.getSelectionStart(), textArea.getSelectionEnd());
		List<RowIndentation> edits = new Reindenter((P2PPNode<?, ?>) parsed.getPrettyPrintDelegate(), "\t").computeIndentations(rows[0],
				rows[1]);
		if (edits.isEmpty()) {
			return;
		}
		textArea.beginAtomicEdit();
		try {
			// from the last row up, so that the offsets of the rows still to change stay valid
			for (int i = edits.size() - 1; i >= 0; i--) {
				RowIndentation edit = edits.get(i);
				int rowStart = textArea.getLineStartOffset(edit.getLine() - 1);
				textArea.getDocument().remove(rowStart, edit.getOldLength());
				textArea.getDocument().insertString(rowStart, edit.getNewIndentation(), null);
			}
		} catch (BadLocationException e) {
			logger.warning("Unexpected " + e);
		} finally {
			textArea.endAtomicEdit();
		}
	}

	private String lastFML;

	/**
	 * Called (always in EDT) when FML pretty print of represented {@link FMLCompilationUnit} may have changed
	 * 
	 * We first check that FML really change, and update text accordingly, preventing the parser to be called again
	 */
	private boolean updatingFMLAsText = false;

	private void updateFMLAsText() {

		if (updatingFMLAsText) {
			// A notification raised while printing (a node linked to a new object): the print in progress already takes it into account.
			// Printing again from here loops until the stack overflows.
			return;
		}
		updatingFMLAsText = true;
		try {
			doUpdateFMLAsText();
		} finally {
			updatingFMLAsText = false;
		}
	}

	private void doUpdateFMLAsText() {

		if (!fmlResource.getCompilationUnit().isFMLPrettyPrintAvailable()) {
			// In this case, we don't care
			return;
		}

		String newFML = fmlResource.getCompilationUnit().getFMLPrettyPrint();

		if (lastFML == null || !lastFML.equals(newFML)) {

			// This is a real change
			// System.out.println(">>>>>>>>>>> Really update FML !!!! ");
			// System.out.println(newFML);
			// Thread.dumpStack();

			String previousFML = getTextArea().getText();
			int caretPosition = getTextArea().getCaretPosition();
			JViewport viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, getTextArea());
			Point viewPosition = viewport != null ? viewport.getViewPosition() : null;

			lastFML = newFML;
			// Only what changed is replaced: the folds, and the view, outside the change are kept, and the change is one undo step
			getTextArea().replaceTextNoParsingAnalysis(newFML);
			// The text comes from the model: they are in sync
			lastParsedText = getTextArea().getText();

			// Replacing the whole text sends the caret to the end and the view with it: put both back where they were
			// (the text is edited from the model, from the inspector for instance, while the user is reading it)
			getTextArea().setCaretPosition(adjustedCaretPosition(previousFML, newFML, caretPosition));
			if (viewport != null) {
				viewport.setViewPosition(viewPosition);
				SwingUtilities.invokeLater(() -> viewport.setViewPosition(viewPosition));
			}

			// The objects are located in the text by the last parsing: an object added from the model has no location until the text is
			// parsed again, and the others have locations in the previous text, shifted by any line added or removed above them (UI-D-9).
			// The browser could not sort them and the editor would highlight the wrong zone. The text is the one of the model, so this
			// parsing is not an edition (see TextUpdate). It also validates the unit again: the decorations of the validation follow the new
			// text
			requestParsingOfModelText();
		}

		updateFMLAsTextRequested = false;

	}

	/**
	 * Delay, in milliseconds, between the last text printed from the model and its parsing: the edits of one action (a wizard that imports
	 * many objects, a refactoring) give a single parsing
	 */
	static final int MODEL_TEXT_PARSING_DELAY = 200;

	/** Parses the text printed from the model once the model stops changing (see {@link #requestParsingOfModelText()}) */
	private final Timer modelTextParsingTimer = new Timer(MODEL_TEXT_PARSING_DELAY, e -> parseModelText());

	{
		modelTextParsingTimer.setRepeats(false);
	}

	/** True once {@link #delete()} was called */
	private boolean deleted = false;

	/** How many times the text printed from the model was parsed again to locate its objects (for the tests) */
	private int modelTextParsingCount = 0;

	int getModelTextParsingCount() {
		return modelTextParsingCount;
	}

	/**
	 * Asks for a parsing of the text printed from the model, so that the locations of its objects in the text are up to date (UI-D-9).
	 * The requests are aggregated: each one postpones the parsing by {@link #MODEL_TEXT_PARSING_DELAY}, and the timer only fires once the
	 * event dispatch thread is free, so the many notifications of one action give one parsing
	 */
	private void requestParsingOfModelText() {
		if (parser != null && !deleted) {
			modelTextParsingTimer.restart();
		}
	}

	/** True while a parsing of the text printed from the model is pending */
	boolean isModelTextParsingPending() {
		return modelTextParsingTimer.isRunning();
	}

	private void parseModelText() {
		if (parser == null || deleted || !getTextArea().getText().equals(lastParsedText)) {
			// The user typed since: the text area parses that text as any edit, the locations come from that parsing
			return;
		}
		modelTextParsingCount++;
		parseImmediately();
	}

	/**
	 * Listen to the parsings of the text: the locations of the objects in the text are then up to date
	 */
	public void addParsingListener(PropertyChangeListener listener) {
		if (parser != null) {
			parser.getPropertyChangeSupport().addPropertyChangeListener(FMLEditorParser.PROPERTY_COMPILATION_UNIT, listener);
		}
	}

	/**
	 * Called to force pretty-print of textual FML from internal representation<br>
	 * ("synchronize" in GUI)
	 */
	public void synchronizeTextualFML() {

		// We prevent the caret to move during operation
		DefaultCaret caret = (DefaultCaret) textArea.getCaret();
		int updatePolicy = caret.getUpdatePolicy();
		caret.setUpdatePolicy(DefaultCaret.NEVER_UPDATE);

		// Update FML
		updateFMLAsText();

		// Reset caret update policy
		caret.setUpdatePolicy(updatePolicy);
	}

	/** The text the compilation unit was last in sync with: the one it was loaded from, the last parsed one, or the last one shown from the model */
	private String lastParsedText = null;

	protected String getLastParsedText() {
		return lastParsedText;
	}

	protected void setLastParsedText(String text) {
		lastParsedText = text;
	}

	/** The text the objects of the compilation unit are located in: the last one parsed */
	private String locatedText = null;

	void setLocatedText(String text) {
		locatedText = text;
	}

	private boolean modelWillChange = false;

	protected void modelWillChange() {
		modelWillChange = true;
	}

	protected void modelHasChanged(boolean requiresNewPrettyPrint) {
		modelWillChange = false;
		if (validationPanel != null) {
			validationPanel.setDataObject(getValidationReport());
		}
		if (requiresNewPrettyPrint) {
			SwingUtilities.invokeLater(new Runnable() {
				@Override
				public void run() {
					updateFMLAsText();
				}
			});
		}
	}

	private static final int KNOB_SIZE = 5;
	private static final int KNOB_SPACE = 2;
	private static final int DIVIDER_SIZE = KNOB_SIZE + 2 * KNOB_SPACE;
	private static final int DIVIDER_KNOB_SIZE = 3 * KNOB_SIZE + 2 * KNOB_SPACE;

	private static final Paint KNOB_PAINTER = new RadialGradientPaint(new Point((KNOB_SIZE - 1) / 2, (KNOB_SIZE - 1) / 2),
			(KNOB_SIZE - 1) / 2, new float[] { 0.0f, 1.0f }, new Color[] { Color.GRAY, Color.LIGHT_GRAY });

	private static final MultiSplitLayoutFactory MSL_FACTORY = new MultiSplitLayoutFactory.DefaultMultiSplitLayoutFactory();

	public static enum LayoutPosition {
		CENTER, RIGHT, BOTTOM;
	}

	protected static Split<?> getDefaultLayout() {
		Split root = MSL_FACTORY.makeColSplit();
		root.setName("ROOT");

		Split middle = getHorizontalSplit(LayoutPosition.CENTER, 0.8, LayoutPosition.RIGHT, 0.2);
		middle.setWeight(0.8);
		middle.setName("middle");

		Leaf<?> bottom = MSL_FACTORY.makeLeaf(LayoutPosition.BOTTOM.name());
		bottom.setWeight(0.2);

		root.setChildren(middle, MSL_FACTORY.makeDivider(), bottom);
		return root;
	}

	protected static Split<?> getHorizontalSplit(LayoutPosition position1, double weight1, LayoutPosition position2, double weight2) {
		Split split = MSL_FACTORY.makeRowSplit();
		Leaf<?> l1 = MSL_FACTORY.makeLeaf(position1.name());
		l1.setWeight(weight1);
		Leaf<?> l2 = MSL_FACTORY.makeLeaf(position2.name());
		l2.setWeight(weight2);
		split.setChildren(l1, MSL_FACTORY.makeDivider(), l2);
		return split;
	}

	protected static Split<?> getVerticalSplit(LayoutPosition position1, double weight1, LayoutPosition position2, double weight2) {
		Split split = MSL_FACTORY.makeColSplit();
		Leaf<?> l1 = MSL_FACTORY.makeLeaf(position1.name());
		l1.setWeight(weight1);
		Leaf<?> l2 = MSL_FACTORY.makeLeaf(position2.name());
		l2.setWeight(weight2);
		split.setChildren(l1, MSL_FACTORY.makeDivider(), l2);
		return split;
	}

	private Highlighter highlighter;
	private HighlightPainter painter;

	/** The highlights added by this editor: the others (selection, marked occurrences, parser notices) belong to the text area */
	private final List<Object> highlightTags = new ArrayList<>();

	public void clearHighlights() {
		for (Object tag : highlightTags) {
			highlighter.removeHighlight(tag);
		}
		highlightTags.clear();
	}

	public void highlightObject(FMLPrettyPrintable object) {
		FMLObjectNode<?, ?, ?> node = (FMLObjectNode<?, ?, ?>) object.getPrettyPrintDelegate();
		if (node == null || node.getRawSource() == null) {
			// When no textual FML source, abort
			return;
		}
		if (node.getLastParsedFragment() == null) {
			// When no parsed fragment, abort
			return;
		}
		// A fragment spanning several lines is reduced to its significant part (identifier, signature, nothing for a compilation unit)
		RawSourceFragment fragment = node.getLastParsedFragment();
		if (fragment.getStartPosition().getLine() != fragment.getEndPosition().getLine()) {
			fragment = node.getHighlightFragment();
		}
		if (fragment == null) {
			return;
		}
		int beginIndex = node.getRawSource().getIndex(fragment.getStartPosition());
		int endIndex = node.getRawSource().getIndex(fragment.getEndPosition());
		// System.out.println("Fragment: "+node.getLastParsedFragment());
		// System.out.println("On selectionne "+beginIndex+"-"+endIndex);
		try {
			Rectangle viewRect = textArea.modelToView(beginIndex);
			if (viewRect != null && scrollPane != null && scrollPane.getBounds() != null) {
				// Keep two lines visible above the object
				viewRect.y = Math.max(0, viewRect.y - 2 * viewRect.height);
				viewRect.height = scrollPane.getBounds().height - 20;
				// Scroll to make the rectangle visible
				textArea.scrollRectToVisible(viewRect);
				// And add highlight
				highlightTags.add(highlighter.addHighlight(beginIndex, endIndex, painter));
			}
		} catch (BadLocationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	public void highlightLine(int lineNb) {
		// System.out.println("Highlighting line "+lineNb);
		FMLCompilationUnitNode cuNode = (FMLCompilationUnitNode) getFMLResource().getCompilationUnit().getPrettyPrintDelegate();
		if (cuNode != null) {
			int index = cuNode.getRawSource().getIndex(cuNode.getRawSource().new RawSourcePosition(lineNb, 0));
			// System.out.println("Index: "+index);
			try {
				Rectangle viewRect = textArea.modelToView(index);
				viewRect.height = scrollPane.getBounds().height - 20;
				// Scroll to make the rectangle visible
				textArea.scrollRectToVisible(viewRect);
				textArea.setCaretPosition(index);
			} catch (BadLocationException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}

		}
	}

	/**
	 * Called when a hyperlink is clicked in the text area.
	 *
	 * @param e
	 *            The event.
	 */
	@Override
	public void hyperlinkUpdate(HyperlinkEvent e) {
		System.out.println("Hyperlink event: " + e.getEventType());
		if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
			URL url = e.getURL();
			if (url == null) {
				UIManager.getLookAndFeel().provideErrorFeedback(null);
			}
			else {
				JOptionPane.showMessageDialog(this, "URL clicked:\n" + url);
			}
		}
	}

}
