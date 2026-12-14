package org.openflexo.fml.controller.widget.fmleditor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.awt.event.ActionEvent;

import javax.swing.Action;

import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.experimental.categories.Category;
import org.openflexo.fml.rstasupport.FMLLanguageSupport;
import org.openflexo.test.UITest;

/**
 * The shortcut that comments and uncomments the lines of the FML editor (UI-F-3). A UI test: the text area cannot be loaded headless
 */
@Category(UITest.class)
public class TestToggleComment {

	private static final String TEXT = "model M {\n\tint n;\n\tint m;\n}\n";

	private FMLRSyntaxTextArea textArea;

	@BeforeClass
	public static void registerFMLTokenMaker() throws ClassNotFoundException {
		// the FML syntax style is registered by the static initializer of FMLEditor
		Class.forName(FMLEditor.class.getName());
	}

	@Before
	public void makeTextArea() {
		// no editor and no parser: the text is edited without being parsed
		textArea = new FMLRSyntaxTextArea(null);
		textArea.setSyntaxEditingStyle(FMLLanguageSupport.SYNTAX_STYLE_FML);
		textArea.setText(TEXT);
	}

	/** Run the action as the menu item does: the source of the event is not the text area */
	private void toggle() {
		textArea.getToggleCommentAction().actionPerformed(new ActionEvent(new Object(), ActionEvent.ACTION_PERFORMED, null));
	}

	@Test
	public void bothShortcutsRunTheAction() {
		Action action = textArea.getToggleCommentAction();
		assertSame(action,
				textArea.getActionMap().get(textArea.getInputMap().get(FMLRSyntaxTextArea.TOGGLE_COMMENT_KEY_STROKE)));
		assertSame(action,
				textArea.getActionMap().get(textArea.getInputMap().get(FMLRSyntaxTextArea.TOGGLE_COMMENT_SLASH_KEY_STROKE)));
		assertEquals(FMLRSyntaxTextArea.TOGGLE_COMMENT_KEY_STROKE, action.getValue(Action.ACCELERATOR_KEY));
	}

	@Test
	public void theLineOfTheCaret() {
		textArea.setCaretPosition(13); // inside "\tint n;"
		toggle();
		assertEquals("model M {\n//\tint n;\n\tint m;\n}\n", textArea.getText());
		toggle();
		assertEquals(TEXT, textArea.getText());
	}

	@Test
	public void theSelectedLines() {
		textArea.select(12, 23); // from "\tint n;" to "\tint m;"
		toggle();
		assertEquals("model M {\n//\tint n;\n//\tint m;\n}\n", textArea.getText());
		toggle();
		assertEquals(TEXT, textArea.getText());
	}

	@Test
	public void linesNotAllCommentedAreCommented() {
		textArea.setText("model M {\n//\tint n;\n\tint m;\n}\n");
		textArea.select(12, 25);
		toggle();
		assertEquals("model M {\n////\tint n;\n//\tint m;\n}\n", textArea.getText());
	}
}
