/**
 * 
 * Copyright (c) 2013-2026, Openflexo
 * Copyright (c) 2012-2012, AgileBirds
 * 
 * This file is part of Flexo-ui, a component of the software infrastructure 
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

package org.openflexo.components.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.openflexo.foundation.FlexoProject;
import org.openflexo.foundation.fml.rt.FMLRTTechnologyAdapter;
import org.openflexo.foundation.project.FlexoProjectResource;
import org.openflexo.foundation.resource.DirectoryResourceCenter;
import org.openflexo.foundation.resource.RepositoryFolder;
import org.openflexo.foundation.test.OpenflexoProjectAtRunTimeTestCase;
import org.openflexo.test.OrderedRunner;
import org.openflexo.test.TestOrder;

/**
 * The folder selector hides the directory of a project ({@code Foo.prj/}) in the resource center that holds it, but offers in its place
 * the root folder of the project when the project is open (UI-F-7).
 */
@RunWith(OrderedRunner.class)
public class TestRepositoryFolderSelectorOpenProjects extends OpenflexoProjectAtRunTimeTestCase {

	private static DirectoryResourceCenter resourceCenter;
	private static FlexoProject<?> project;
	private static FMLRTTechnologyAdapter fmlRTTechnologyAdapter;

	@Test
	@TestOrder(1)
	public void testOpenProjectIsOfferedInPlace() throws Exception {
		instanciateTestServiceManager();
		resourceCenter = makeNewDirectoryResourceCenter();
		project = createProjectInResourceCenter("Foo", resourceCenter).getProject();
		fmlRTTechnologyAdapter = serviceManager.getTechnologyAdapterService().getTechnologyAdapter(FMLRTTechnologyAdapter.class);

		RepositoryFolder<?, ?> rcRoot = fmlRTTechnologyAdapter.getGlobalRepository(resourceCenter).getRootFolder();
		Map<Object, List<FlexoProjectResource<?>>> projects = FIBRepositoryFolderSelector.collectProjectResources(resourceCenter);
		List<RepositoryFolder<?, ?>> offered = FIBRepositoryFolderSelector.getOpenProjectRootFolders(rcRoot, projects);
		assertEquals(1, offered.size());
		RepositoryFolder<?, ?> projectRoot = fmlRTTechnologyAdapter.getGlobalRepository(project).getRootFolder();
		assertSame(projectRoot, offered.get(0));
		assertSame(project, projectRoot.getResourceRepository().getResourceCenter());

		// The project root is not hidden itself (only the project directory seen from the resource center that holds it)
		assertFalse(FIBRepositoryFolderSelector.isInResourceDirectory(projectRoot,
				FIBRepositoryFolderSelector.collectResourceDirectories(project)));
		// While the project directory is a resource directory of that resource center
		assertTrue(FIBRepositoryFolderSelector.collectResourceDirectories(resourceCenter).contains(project.getBaseArtefact()));
	}

	/**
	 * A project opened on its own (not inside a resource center) lists its own project resource among its resources: its root folder,
	 * whose directory is the project directory, must still be shown (seen in the running application, 2026-12-14)
	 */
	@Test
	@TestOrder(2)
	public void testStandaloneProjectRootIsShown() {
		FlexoProject<?> standalone = createStandaloneProject("Bar").getProject();
		RepositoryFolder<?, ?> root = fmlRTTechnologyAdapter.getGlobalRepository(standalone).getRootFolder();
		assertFalse(FIBRepositoryFolderSelector.isInResourceDirectory(root, FIBRepositoryFolderSelector.collectResourceDirectories(standalone)));
	}

	@Test
	@TestOrder(3)
	public void testClosedProjectIsNotOffered() {
		project.close();
		RepositoryFolder<?, ?> rcRoot = fmlRTTechnologyAdapter.getGlobalRepository(resourceCenter).getRootFolder();
		assertTrue(FIBRepositoryFolderSelector
				.getOpenProjectRootFolders(rcRoot, FIBRepositoryFolderSelector.collectProjectResources(resourceCenter)).isEmpty());
	}
}
