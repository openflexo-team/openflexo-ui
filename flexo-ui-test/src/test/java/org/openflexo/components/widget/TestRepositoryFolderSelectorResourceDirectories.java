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
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Test;
import org.openflexo.foundation.fml.FMLTechnologyAdapter;
import org.openflexo.foundation.fml.rt.FMLRTTechnologyAdapter;
import org.openflexo.foundation.resource.FlexoResource;
import org.openflexo.foundation.resource.FlexoResourceCenter;
import org.openflexo.foundation.resource.RepositoryFolder;
import org.openflexo.foundation.resource.ResourceRepository;
import org.openflexo.foundation.technologyadapter.TechnologyAdapter;
import org.openflexo.foundation.test.OpenflexoTestCase;

/**
 * The folder selector hides the folders that are the directory of a resource ({@code Foo.fml/}, {@code Foo.fml.rt/}, a project) or lie
 * inside one:
 * the technology adapters create a repository folder for each directory they explore, those included (UI-F-7).
 */
public class TestRepositoryFolderSelectorResourceDirectories extends OpenflexoTestCase {

	/**
	 * The expectation, computed otherwise than the selector does: the folder, or one of its ancestors, is a {@code .fml}, {@code .fml.rt} or
	 * {@code .prj} directory that holds the serialization artefact of a resource (a directory with such a name and no resource is shown)
	 */
	private static boolean isInResourceDirectory(RepositoryFolder<?, ?> folder, Set<Object> artefactContainers) {
		for (RepositoryFolder<?, ?> current = folder; current != null && !current.isRootFolder(); current = current.getParentFolder()) {
			if ((current.getName().endsWith(".fml") || current.getName().endsWith(".fml.rt") || current.getName().endsWith(".prj"))
					&& artefactContainers.contains(current.getSerializationArtefact())) {
				return true;
			}
		}
		return false;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static Set<Object> artefactContainers(FlexoResourceCenter rc) {
		Set<Object> returned = new HashSet<>();
		for (Object r : rc.getAllResources()) {
			FlexoResource<?> resource = (FlexoResource<?>) r;
			if (resource.getIODelegate() != null && resource.getIODelegate().getSerializationArtefact() != null) {
				returned.add(rc.getContainer(resource.getIODelegate().getSerializationArtefact()));
			}
		}
		return returned;
	}

	private static void collect(RepositoryFolder<?, ?> folder, List<RepositoryFolder<?, ?>> into) {
		into.add(folder);
		for (RepositoryFolder<?, ?> child : folder.getChildren()) {
			collect(child, into);
		}
	}

	@Test
	public void testResourceDirectoriesAreHidden() {
		instanciateTestServiceManager();
		int hidden = 0;
		int shown = 0;
		List<TechnologyAdapter<?>> adapters = List.of(
				serviceManager.getTechnologyAdapterService().getTechnologyAdapter(FMLTechnologyAdapter.class),
				serviceManager.getTechnologyAdapterService().getTechnologyAdapter(FMLRTTechnologyAdapter.class));
		for (TechnologyAdapter<?> ta : adapters) {
			for (FlexoResourceCenter<?> rc : serviceManager.getResourceCenterService().getResourceCenters()) {
				ResourceRepository<?, ?> repository = ta.getGlobalRepository(rc);
				if (repository == null || repository.getRootFolder() == null) {
					continue;
				}
				Set<Object> directories = FIBRepositoryFolderSelector.collectResourceDirectories(rc);
				Set<Object> containers = artefactContainers(rc);
				List<RepositoryFolder<?, ?>> folders = new ArrayList<>();
				collect(repository.getRootFolder(), folders);
				for (RepositoryFolder<?, ?> folder : folders) {
					boolean expected = isInResourceDirectory(folder, containers);
					assertEquals(folder.getPathRelativeToRepository() + " in " + rc, expected,
							FIBRepositoryFolderSelector.isInResourceDirectory(folder, directories));
					if (expected) {
						hidden++;
					}
					else {
						shown++;
					}
				}
			}
		}
		// Both cases must be met, or the test proves nothing
		assertTrue("no resource directory among the folders", hidden > 0);
		assertTrue("no ordinary folder", shown > 0);
	}
}
