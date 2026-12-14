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
import org.openflexo.foundation.fml.FMLCompilationUnit;
import org.openflexo.foundation.fml.FMLObject;
import org.openflexo.foundation.fml.FMLTechnologyAdapter;
import org.openflexo.foundation.fml.FlexoBehaviour;
import org.openflexo.foundation.fml.FlexoConcept;
import org.openflexo.foundation.fml.FlexoProperty;
import org.openflexo.foundation.fml.VirtualModel;
import org.openflexo.foundation.fml.rm.CompilationUnitResource;
import org.openflexo.foundation.fml.rm.CompilationUnitResourceFactory;
import org.openflexo.foundation.resource.DirectoryResourceCenter;
import org.openflexo.gina.test.OpenflexoFIBTestCase;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;
import org.openflexo.test.UITest;

/**
 * UI-F-6: what a position in the text of the {@link FMLEditor} designates, the object at the base of its contextual menu: the most precise
 * object holding it, its enclosing behaviours, concepts and compilation unit; a text edited since its last parsing is parsed first, and a
 * text that does not parse designates nothing.
 *
 * @author sylvain
 *
 */
@RunWith(OrderedRunner.class)
public class TestFMLTextContext extends OpenflexoFIBTestCase {

	private static final String URI = "http://openflexo.org/test/TestResourceCenter/Context.fml";

	// @formatter:off
	private static final String FML = "@URI(\"" + URI + "\")\n"
			+ "model Context {\n"
			+ "\tconcept Book {\n"
			+ "\t\tString title;\n"
			+ "\t\trename(String newTitle) {\n"
			+ "\t\t\ttitle = newTitle;\n"
			+ "\t\t}\n"
			+ "\t}\n"
			+ "}\n";
	// @formatter:on

	private static FMLEditor editor;
	private static CompilationUnitResource resource;
	private static FMLCompilationUnit unit;
	private static VirtualModel model;
	private static FlexoConcept book;

	/** The context at the first occurrence of <code>before</code> in the text of the editor */
	private static FMLTextContext contextAt(String before, boolean parseIfNeeded) throws Exception {
		String text = editor.getTextArea().getText();
		int offset = text.indexOf(before);
		assertTrue("Not in the text: " + before, offset >= 0);
		FMLTextContext[] returned = new FMLTextContext[1];
		SwingUtilities.invokeAndWait(() -> returned[0] = editor.getContextAt(offset, parseIfNeeded));
		return returned[0];
	}

	private static void parseIfNeeded() throws Exception {
		SwingUtilities.invokeAndWait(() -> {});
		SwingUtilities.invokeAndWait(() -> editor.getContextAt(0, true));
	}

	private static void setText(String text) throws Exception {
		SwingUtilities.invokeAndWait(() -> editor.getTextArea().setText(text));
	}

	@Test
	@TestOrder(1)
	@Category(UITest.class)
	public void testOpenEditor() throws Exception {
		instanciateTestServiceManager();
		DirectoryResourceCenter rc = makeNewDirectoryResourceCenter(serviceManager);
		FMLTechnologyAdapter fmlTA = serviceManager.getTechnologyAdapterService().getTechnologyAdapter(FMLTechnologyAdapter.class);
		CompilationUnitResourceFactory factory = fmlTA.getCompilationUnitResourceFactory();
		resource = factory.makeTopLevelCompilationUnitResource("Context", URI, fmlTA.getGlobalRepository(rc).getRootFolder(), true);

		SwingUtilities.invokeAndWait(() -> {
			editor = new FMLEditor(resource, null);
			editor.getTextArea().setText(FML);
			editor.parseImmediately();
		});
		unit = resource.getCompilationUnit();
		model = unit.getVirtualModel();
		book = model.getFlexoConcept("Book");
		assertNotNull(editor.getTextArea().getText(), book);
		// The model may be printed again (imports added by the parsing): its objects are only located in that text once it is parsed
		parseIfNeeded();
		assertTrue(editor.areObjectsLocatedInText());
	}

	@Test
	@TestOrder(2)
	@Category(UITest.class)
	public void testConceptName() throws Exception {
		FMLTextContext context = contextAt("ook {", false);
		assertTrue(context.areLocationsValid());
		assertSame(book, context.getDesignatedObject());
		assertEquals(Arrays.asList(model, unit), context.getEnclosingObjects());
	}

	@Test
	@TestOrder(3)
	@Category(UITest.class)
	public void testProperty() throws Exception {
		FMLTextContext context = contextAt("title;", false);
		FlexoProperty<?> title = book.getDeclaredProperty("title");
		assertNotNull(title);
		assertSame(title, context.getDesignatedObject());
		assertEquals(Arrays.asList(book, model, unit), context.getEnclosingObjects());
	}

	@Test
	@TestOrder(4)
	@Category(UITest.class)
	public void testBehaviourBody() throws Exception {
		FlexoBehaviour rename = book.getDeclaredFlexoBehaviour("rename", String.class);
		assertNotNull(rename);
		FMLTextContext context = contextAt("= newTitle", false);
		// The statement holds the position, the behaviour is designated
		assertTrue(context.getObjects().toString(), context.getObjects().size() > 4);
		assertSame(rename, context.getDesignatedObject());
		assertEquals(Arrays.asList(book, model, unit), context.getEnclosingObjects());
	}

	@Test
	@TestOrder(5)
	@Category(UITest.class)
	public void testOutsideTheModel() throws Exception {
		// An annotation designates the object it annotates
		FMLTextContext context = contextAt("@URI", false);
		assertTrue(context.areLocationsValid());
		assertSame(model, context.getDesignatedObject());
		assertEquals(Arrays.asList(unit), context.getEnclosingObjects());
	}

	@Test
	@TestOrder(6)
	@Category(UITest.class)
	public void testEditedTextIsParsedFirst() throws Exception {
		String edited = editor.getTextArea().getText().replace("\t}\n}\n", "\t}\n\tconcept Shelf {\n\t}\n}\n");
		assertTrue(edited.contains("Shelf"));
		setText(edited);
		assertFalse(editor.areObjectsLocatedInText());
		// Without parsing, the objects are not located in this text
		assertFalse(contextAt("Shelf", false).areLocationsValid());
		FMLTextContext context = contextAt("Shelf", true);
		assertTrue(context.areLocationsValid());
		FlexoConcept shelf = model.getFlexoConcept("Shelf");
		assertNotNull(shelf);
		assertSame(shelf, context.getDesignatedObject());
	}

	@Test
	@TestOrder(7)
	@Category(UITest.class)
	public void testTextThatDoesNotParse() throws Exception {
		String fixed = editor.getTextArea().getText();
		String broken = fixed.replace("String title;", "String title");
		setText(broken);
		FMLTextContext context = contextAt("ook {", true);
		assertFalse(context.areLocationsValid());
		assertNull(context.getDesignatedObject());
		assertTrue(context.getEnclosingObjects().isEmpty());
		// Once fixed, the text designates again
		setText(fixed);
		assertSame(book, contextAt("ook {", true).getDesignatedObject());
	}

	@Test
	@TestOrder(8)
	@Category(UITest.class)
	public void testLabels() throws Exception {
		// The name of the object is in the text of its submenu, whatever the language
		assertTrue(FMLEditor.labelOf(book), FMLEditor.labelOf(book).contains("Book"));
		assertTrue(FMLEditor.labelOf(model), FMLEditor.labelOf(model).contains("Context"));
		String label = FMLEditor.labelOf(book.getDeclaredFlexoBehaviour("rename", String.class));
		assertTrue(label, label.contains("rename") && !label.contains("$"));
		// No FML application, no menu
		JPopupMenuHolder holder = new JPopupMenuHolder();
		SwingUtilities.invokeAndWait(() -> holder.menu = editor.makeFMLMenu(0));
		assertNull(holder.menu);
		SwingUtilities.invokeAndWait(() -> editor.delete());
	}

	private static class JPopupMenuHolder {
		javax.swing.JPopupMenu menu;
	}
}
