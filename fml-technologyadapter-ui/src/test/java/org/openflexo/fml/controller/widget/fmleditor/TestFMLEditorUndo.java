/**
 *
 * Copyright (c) 2026, Openflexo
 *
 * This file is part of Openflexo-technology-adapter-ui, a component of the software infrastructure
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
 *          of EPL 1.0, the licensors of this Program grant you additional
 *          permission to convey the resulting work. *
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR
 * PURPOSE.
 *
 * See http://www.openflexo.org/license.html for details.
 *
 *
 * Please contact Openflexo (openflexo-contacts@openflexo.org)
 * or visit www.openflexo.org if you need additional information.
 *
 */


package org.openflexo.fml.controller.widget.fmleditor;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import javax.swing.SwingUtilities;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import org.junit.runner.RunWith;
import org.openflexo.action.FMLTextTransfer;
import org.openflexo.foundation.FlexoObject;
import org.openflexo.foundation.action.FlexoUndoManager;
import org.openflexo.foundation.fml.FMLTechnologyAdapter;
import org.openflexo.foundation.fml.FlexoConcept;
import org.openflexo.foundation.fml.VirtualModel;
import org.openflexo.foundation.fml.action.CreateFlexoConcept;
import org.openflexo.foundation.fml.rm.CompilationUnitResource;
import org.openflexo.foundation.fml.rm.CompilationUnitResourceFactory;
import org.openflexo.foundation.resource.DirectoryResourceCenter;
import org.openflexo.gina.test.OpenflexoFIBTestCase;
import org.openflexo.pamela.undo.CompoundEdit;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;
import org.openflexo.test.UITest;

/**
 * UI-F-6: undo in the {@link FMLEditor}. A change of the model is printed into the text as a minimal edit, one step of the undo history of
 * the text, which undoes it (text and model); the edits of a parsing are one named step of the undo history of the application, and a
 * parsing of the same text records nothing. Copied FML objects give their FML text.
 *
 * @author sylvain
 *
 */
@RunWith(OrderedRunner.class)
public class TestFMLEditorUndo extends OpenflexoFIBTestCase {

	private static final String URI = "http://openflexo.org/test/TestResourceCenter/Undo.fml";

	// @formatter:off
	private static final String FML = "@URI(\"" + URI + "\")\n"
			+ "model Undo {\n"
			+ "\tconcept Book {\n"
			+ "\t\tString title;\n"
			+ "\t}\n"
			+ "}\n";
	// @formatter:on

	private static FMLEditor editor;
	private static CompilationUnitResource resource;
	private static VirtualModel model;
	private static FlexoUndoManager undoManager;

	/** Waits until the event dispatch thread has run what is queued (a print of the model, a parsing) */
	private static void flush() throws Exception {
		for (int i = 0; i < 3; i++) {
			SwingUtilities.invokeAndWait(() -> {});
			Thread.sleep(2 * FMLEditor.MODEL_TEXT_PARSING_DELAY);
		}
		SwingUtilities.invokeAndWait(() -> {});
	}

	private static String text() {
		return editor.getTextArea().getText();
	}

	@Test
	@TestOrder(1)
	@Category(UITest.class)
	public void testChangedRange() {
		assertNull(FMLRSyntaxTextArea.changedRange("abc", "abc"));
		// Insertion in the middle: nothing removed, 2 inserted at 1
		assertArrayEquals(new int[] { 1, 0, 2 }, FMLRSyntaxTextArea.changedRange("ac", "axyc"));
		// Removal at the end
		assertArrayEquals(new int[] { 2, 2, 0 }, FMLRSyntaxTextArea.changedRange("abcd", "ab"));
		// Replacement; a repeated character is not counted twice in prefix and suffix
		assertArrayEquals(new int[] { 1, 1, 1 }, FMLRSyntaxTextArea.changedRange("aba", "aca"));
		// The common beginning is taken first: the character is inserted at the end
		assertArrayEquals(new int[] { 2, 0, 1 }, FMLRSyntaxTextArea.changedRange("aa", "aaa"));
	}

	@Test
	@TestOrder(2)
	@Category(UITest.class)
	public void testOpenEditor() throws Exception {
		instanciateTestServiceManager();
		undoManager = serviceManager.getEditingContext().getUndoManager();
		assertNotNull(undoManager);
		DirectoryResourceCenter rc = makeNewDirectoryResourceCenter(serviceManager);
		FMLTechnologyAdapter fmlTA = serviceManager.getTechnologyAdapterService().getTechnologyAdapter(FMLTechnologyAdapter.class);
		CompilationUnitResourceFactory factory = fmlTA.getCompilationUnitResourceFactory();
		resource = factory.makeTopLevelCompilationUnitResource("Undo", URI, fmlTA.getGlobalRepository(rc).getRootFolder(), true);
		SwingUtilities.invokeAndWait(() -> {
			editor = new FMLEditor(resource, null);
			editor.getTextArea().setText(FML);
			editor.parseImmediately();
		});
		flush();
		model = resource.getCompilationUnit().getVirtualModel();
		assertNotNull(text(), model.getFlexoConcept("Book"));
	}

	@Test
	@TestOrder(3)
	@Category(UITest.class)
	public void testParsingTheSameTextRecordsNothing() throws Exception {
		flush();
		CompoundEdit before = undoManager.editToBeUndone();
		CompoundEdit current = undoManager.getCurrentEdition();
		SwingUtilities.invokeAndWait(() -> editor.parseImmediately());
		assertSame(before, undoManager.editToBeUndone());
		assertSame(current, undoManager.getCurrentEdition());
	}

	@Test
	@TestOrder(4)
	@Category(UITest.class)
	public void testParsingAnEditedTextIsOneNamedStep() throws Exception {
		String edited = text().replace("String title;", "String title;\n\t\tint pages;");
		SwingUtilities.invokeAndWait(() -> {
			editor.getTextArea().setText(edited);
			editor.parseImmediately();
		});
		assertNotNull(model.getFlexoConcept("Book").getDeclaredProperty("pages"));
		assertFalse("The edition of the text is still being recorded", undoManager.isBeeingRecording());
		assertEquals(FMLEditorLocalization.locales().localizedForKey(FMLEditorParser.FML_TEXT_EDITION),
				undoManager.editToBeUndone().getPresentationName());
		flush();
	}

	@Test
	@TestOrder(5)
	@Category(UITest.class)
	public void testEditOutsideActionStaysItsOwnStep() throws Exception {
		flush();
		FlexoConcept book = model.getFlexoConcept("Book");
		// An edit outside any action opens an unidentified recording
		SwingUtilities.invokeAndWait(() -> book.setDescription("A book"));
		assertTrue(undoManager.isBeeingRecording());
		String edited = text().replace("int pages;", "int pages;\n\t\tint year;");
		SwingUtilities.invokeAndWait(() -> {
			editor.getTextArea().setText(edited);
			editor.parseImmediately();
		});
		assertNotNull(book.getDeclaredProperty("year"));
		assertFalse(undoManager.isBeeingRecording());
		CompoundEdit textEdition = undoManager.editToBeUndone();
		assertEquals(FMLEditorLocalization.locales().localizedForKey(FMLEditorParser.FML_TEXT_EDITION), textEdition.getPresentationName());
		// Undoing the edition of the text leaves the earlier edit as the next step: the history goes on
		SwingUtilities.invokeAndWait(() -> undoManager.undo());
		assertNull(book.getDeclaredProperty("year"));
		assertTrue(undoManager.canUndo());
		assertTrue(textEdition != undoManager.editToBeUndone());
		assertEquals("A book", book.getDescription());
		SwingUtilities.invokeAndWait(() -> undoManager.undo());
		assertNull(book.getDescription());
		flush();
	}

	@Test
	@TestOrder(6)
	@Category(UITest.class)
	public void testModelChangeIsOneTextUndoStep() throws Exception {
		String before = text();
		SwingUtilities.invokeAndWait(() -> editor.getTextArea().discardAllEdits());
		SwingUtilities.invokeAndWait(() -> {
			CreateFlexoConcept action = CreateFlexoConcept.actionType.makeNewAction(model, null, null);
			action.setNewFlexoConceptName("Shelf");
			action.doAction();
			assertTrue(action.hasActionExecutionSucceeded());
		});
		flush();
		String after = text();
		assertTrue(after, after.contains("concept Shelf"));
		// Only what changed was replaced: the text before the new concept is the same
		int[] change = FMLRSyntaxTextArea.changedRange(before, after);
		assertNotNull(change);
		assertTrue(after, change[0] > before.indexOf("concept Book"));

		// One undo of the text removes the concept, from the text and, once it is parsed, from the model
		assertTrue(editor.getTextArea().canUndo());
		SwingUtilities.invokeAndWait(() -> {
			editor.getTextArea().undoLastAction();
			editor.parseImmediately();
		});
		assertEquals(before, text());
		assertNull(model.getFlexoConcept("Shelf"));
		assertFalse(editor.getTextArea().canUndo());
		flush();
	}

	@Test
	@TestOrder(7)
	@Category(UITest.class)
	public void testFMLTextOfCopiedObjects() throws Exception {
		FlexoConcept book = model.getFlexoConcept("Book");
		FlexoObject title = book.getDeclaredProperty("title");
		String bookText = FMLTextTransfer.fmlTextOf(Arrays.asList(book));
		assertNotNull(bookText);
		assertTrue(bookText, bookText.contains("concept Book") && bookText.contains("title"));
		// The property is inside the concept: its text is not repeated
		assertEquals(bookText, FMLTextTransfer.fmlTextOf(Arrays.asList(title, book)));
		String titleText = FMLTextTransfer.fmlTextOf(Arrays.asList(title));
		assertTrue(titleText, titleText.contains("title") && !titleText.contains("concept"));
		assertNull(FMLTextTransfer.fmlTextOf(Arrays.asList(resource)));
		SwingUtilities.invokeAndWait(() -> editor.delete());
	}
}
