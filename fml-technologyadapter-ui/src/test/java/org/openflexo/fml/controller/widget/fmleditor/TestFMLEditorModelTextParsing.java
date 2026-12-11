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
import static org.junit.Assert.assertTrue;

import javax.swing.SwingUtilities;

import org.junit.Test;
import org.junit.experimental.categories.Category;
import org.junit.runner.RunWith;
import org.openflexo.foundation.fml.FMLCompilationUnit;
import org.openflexo.foundation.fml.FMLTechnologyAdapter;
import org.openflexo.foundation.fml.FlexoConcept;
import org.openflexo.foundation.fml.action.CreateFlexoConcept;
import org.openflexo.foundation.fml.action.CreateVirtualModelImport;
import org.openflexo.foundation.fml.parser.FMLObjectNode;
import org.openflexo.foundation.fml.rm.CompilationUnitResource;
import org.openflexo.foundation.fml.rm.CompilationUnitResourceFactory;
import org.openflexo.foundation.resource.DirectoryResourceCenter;
import org.openflexo.gina.test.OpenflexoFIBTestCase;
import org.openflexo.p2pp.RawSource.RawSourceFragment;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;
import org.openflexo.test.UITest;

/**
 * UI-D-9: when the model changes the text of the {@link FMLEditor} (here, imports added by an action), the text is parsed again, so that
 * the objects are located in the text displayed (what the editor highlights when they are selected in the browser); the edits of one action
 * give a single parsing, and a closed editor no longer follows the model.
 *
 * @author sylvain
 *
 */
@RunWith(OrderedRunner.class)
public class TestFMLEditorModelTextParsing extends OpenflexoFIBTestCase {

	private static final String BASE_URI = "http://openflexo.org/test/TestResourceCenter/";

	private static FMLEditor editor;
	private static CompilationUnitResource importing;
	private static CompilationUnitResource[] imported = new CompilationUnitResource[3];
	private static CompilationUnitResource fourth;
	private static FlexoConcept concept;

	/** Waits until the event dispatch thread has run what is queued, and the pending parsing of the model text (if any) is done */
	private static void waitForModelTextParsing() throws Exception {
		long deadline = System.currentTimeMillis() + 10000;
		boolean[] pending = new boolean[] { true };
		while (pending[0] && System.currentTimeMillis() < deadline) {
			Thread.sleep(50);
			SwingUtilities.invokeAndWait(() -> pending[0] = editor.isModelTextParsingPending());
		}
		assertFalse("The parsing of the model text never ran", pending[0]);
		// Let the parsing itself (run by the timer) and what it queues complete
		SwingUtilities.invokeAndWait(() -> {});
	}

	/** Index, in the text of the editor, where the concept starts according to the last parsing */
	private static int locatedIndex(FlexoConcept object) {
		FMLObjectNode<?, ?, ?> node = (FMLObjectNode<?, ?, ?>) object.getPrettyPrintDelegate();
		RawSourceFragment fragment = node.getLastParsedFragment();
		assertNotNull("The concept is not located in the text", fragment);
		return node.getRawSource().getIndex(fragment.getStartPosition());
	}

	@Test
	@TestOrder(1)
	@Category(UITest.class)
	public void testOpenEditor() throws Exception {
		instanciateTestServiceManager();
		DirectoryResourceCenter rc = makeNewDirectoryResourceCenter(serviceManager);
		FMLTechnologyAdapter fmlTA = serviceManager.getTechnologyAdapterService().getTechnologyAdapter(FMLTechnologyAdapter.class);
		CompilationUnitResourceFactory factory = fmlTA.getCompilationUnitResourceFactory();
		importing = factory.makeTopLevelCompilationUnitResource("Importing", BASE_URI + "Importing.fml",
				fmlTA.getGlobalRepository(rc).getRootFolder(), true);
		for (int i = 0; i < imported.length; i++) {
			imported[i] = factory.makeTopLevelCompilationUnitResource("Imported" + i, BASE_URI + "Imported" + i + ".fml",
					fmlTA.getGlobalRepository(rc).getRootFolder(), true);
		}
		fourth = factory.makeTopLevelCompilationUnitResource("Imported3", BASE_URI + "Imported3.fml",
				fmlTA.getGlobalRepository(rc).getRootFolder(), true);
		CreateFlexoConcept createConcept = CreateFlexoConcept.actionType
				.makeNewAction(importing.getLoadedResourceData().getVirtualModel(), null, null);
		createConcept.setNewFlexoConceptName("Located");
		createConcept.doAction();
		assertTrue(createConcept.hasActionExecutionSucceeded());
		concept = createConcept.getNewFlexoConcept();

		SwingUtilities.invokeAndWait(() -> editor = new FMLEditor(importing, null));
		waitForModelTextParsing();
		String text = editor.getTextArea().getText();
		assertTrue(text, text.substring(locatedIndex(concept)).startsWith("public concept Located"));
	}

	@Test
	@TestOrder(2)
	@Category(UITest.class)
	public void testImportsShiftLocationsAndParseOnce() throws Exception {
		int parsingsBefore = editor.getModelTextParsingCount();
		FMLCompilationUnit unit = importing.getLoadedResourceData();

		// One action of the user adding several imports: all of it runs in the event dispatch thread before the parsing can start
		SwingUtilities.invokeAndWait(() -> {
			for (CompilationUnitResource resource : imported) {
				CreateVirtualModelImport action = CreateVirtualModelImport.actionType.makeNewAction(unit, null, null);
				action.setImportedResource(resource);
				action.doAction();
				assertTrue(action.hasActionExecutionSucceeded());
			}
		});
		waitForModelTextParsing();

		String text = editor.getTextArea().getText();
		for (CompilationUnitResource resource : imported) {
			assertTrue(text, text.contains("import VirtualModel " + resource.getName() + " from"));
		}
		assertEquals("The edits of one action must give a single parsing", parsingsBefore + 1, editor.getModelTextParsingCount());
		// The parsing itself does not ask for another one
		Thread.sleep(3 * FMLEditor.MODEL_TEXT_PARSING_DELAY);
		waitForModelTextParsing();
		assertEquals("The parsing of the model text asked for another one", parsingsBefore + 1, editor.getModelTextParsingCount());
		assertTrue("The concept is located in a previous text: " + text, text.substring(locatedIndex(concept)).startsWith("public concept Located"));
	}

	@Test
	@TestOrder(3)
	@Category(UITest.class)
	public void testDeletedEditorNoLongerParses() throws Exception {
		SwingUtilities.invokeAndWait(() -> editor.delete());
		int parsingsBefore = editor.getModelTextParsingCount();
		String textBefore = editor.getTextArea().getText();
		FMLCompilationUnit unit = importing.getLoadedResourceData();

		SwingUtilities.invokeAndWait(() -> {
			CreateVirtualModelImport action = CreateVirtualModelImport.actionType.makeNewAction(unit, null, null);
			action.setImportedResource(fourth);
			action.doAction();
			assertTrue(action.hasActionExecutionSucceeded());
		});
		Thread.sleep(3 * FMLEditor.MODEL_TEXT_PARSING_DELAY);
		waitForModelTextParsing();

		assertEquals("A closed editor printed the model again", textBefore, editor.getTextArea().getText());
		assertEquals("A closed editor parsed the model text again", parsingsBefore, editor.getModelTextParsingCount());
	}
}

