/**
 * 
 * Copyright (c) 2013-2014, Openflexo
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import org.openflexo.foundation.FlexoProject;
import org.openflexo.foundation.project.FlexoProjectResource;
import org.openflexo.foundation.resource.DirectoryBasedIODelegate;
import org.openflexo.foundation.resource.DirectoryBasedJarIODelegate;
import org.openflexo.foundation.resource.FlexoIODelegate;
import org.openflexo.foundation.resource.FlexoResource;
import org.openflexo.foundation.resource.FlexoResourceCenter;
import org.openflexo.foundation.resource.RepositoryFolder;
import org.openflexo.foundation.resource.ResourceData;
import org.openflexo.foundation.resource.ResourceManager;
import org.openflexo.foundation.technologyadapter.TechnologyAdapter;
import org.openflexo.foundation.technologyadapter.TechnologyAdapterResourceRepository;
import org.openflexo.rm.Resource;
import org.openflexo.rm.ResourceLocator;

/**
 * Widget allowing to select a Resource while browsing in Information Space<br>
 * You may select a resource kind.
 * 
 * @author sguerin
 * 
 */
@SuppressWarnings("serial")
public class FIBRepositoryFolderSelector extends FIBFlexoObjectSelector<RepositoryFolder> {

	static final Logger logger = Logger.getLogger(FIBRepositoryFolderSelector.class.getPackage().getName());

	public static Resource FIB_FILE = ResourceLocator.locateResource("Fib/RepositoryFolderSelector.fib");

	private ResourceManager resourceManager;
	private TechnologyAdapter<?> technologyAdapter;
	private FlexoResourceCenter<?> resourceCenter;
	private Class<? extends ResourceData<?>> resourceDataClass;
	private boolean hideResourceDirectories = true;
	private boolean showResources = true;
	/** Directories of the resources of each resource center, computed once when needed */
	private final Map<FlexoResourceCenter<?>, Set<Object>> resourceDirectories = new HashMap<>();
	/** Project resources of each resource center, by the directory that holds the project directory, computed once when needed */
	private final Map<FlexoResourceCenter<?>, Map<Object, List<FlexoProjectResource<?>>>> projectResources = new HashMap<>();

	public FIBRepositoryFolderSelector(RepositoryFolder editedObject) {
		super(editedObject);
		// logger.info(">>>>>>>>>> Create FIBResourceSelector: " + Integer.toHexString(hashCode()));
	}

	@Override
	public Resource getFIBResource() {
		return FIB_FILE;
	}

	@Override
	public Class<RepositoryFolder> getRepresentedType() {
		return RepositoryFolder.class;
	}

	@Override
	public String renderedString(RepositoryFolder editedObject) {
		if (editedObject != null) {
			// System.out.println("path relative to repo: " + editedObject + " value=" + editedObject.getPathRelativeToRepository());
			return editedObject.getPathRelativeToRepository();
		}
		return "";
	}

	public ResourceManager getResourceManager() {
		return resourceManager;
	}

	@CustomComponentParameter(name = "resourceManager", type = CustomComponentParameter.Type.MANDATORY)
	public void setResourceManager(ResourceManager resourceManager) {

		if (this.resourceManager != resourceManager) {
			ResourceManager oldValue = this.resourceManager;
			this.resourceManager = resourceManager;
			getPropertyChangeSupport().firePropertyChange("resourceManager", oldValue, resourceManager);
			getPropertyChangeSupport().firePropertyChange("rootObject", null, getRootObject());
			updateCustomPanel(getEditedObject());
		}
	}

	public TechnologyAdapter<?> getTechnologyAdapter() {
		return technologyAdapter;
	}

	@CustomComponentParameter(name = "technologyAdapter", type = CustomComponentParameter.Type.OPTIONAL)
	public void setTechnologyAdapter(TechnologyAdapter<?> technologyAdapter) {
		if (this.technologyAdapter != technologyAdapter) {
			TechnologyAdapter<?> oldValue = this.technologyAdapter;
			this.technologyAdapter = technologyAdapter;
			getPropertyChangeSupport().firePropertyChange("technologyAdapter", oldValue, technologyAdapter);
			getPropertyChangeSupport().firePropertyChange("rootObject", null, getRootObject());
			updateCustomPanel(getEditedObject());
		}
	}

	public Object getRootObject() {
		if (getTechnologyAdapter() != null) {
			return getTechnologyAdapter();
		}
		else {
			return getResourceManager();
		}
	}

	public FlexoResourceCenter<?> getResourceCenter() {
		return resourceCenter;
	}

	public void setResourceCenter(FlexoResourceCenter<?> resourceCenter) {
		if (resourceCenter == null || !resourceCenter.equals(this.resourceCenter)) {
			FlexoResourceCenter<?> oldValue = this.resourceCenter;
			this.resourceCenter = resourceCenter;
			getPropertyChangeSupport().firePropertyChange("resourceCenter", oldValue, resourceCenter);
		}
	}

	// IMPORTANT: used in ResourceSelector.fib
	public <RD extends ResourceData<RD>> Class<RD> getTypedResourceDataClass() {
		return (Class<RD>) resourceDataClass;
	}

	public Class<? extends ResourceData<?>> getResourceDataClass() {
		return resourceDataClass;
	}

	@CustomComponentParameter(name = "resourceDataClass", type = CustomComponentParameter.Type.OPTIONAL)
	public void setResourceDataClass(Class<? extends ResourceData<?>> resourceDataClass) {
		// System.out.println("set resource data class with " + resourceDataClass);
		this.resourceDataClass = resourceDataClass;
		fireEditedObjectChanged();
	}

	public boolean getShowResources() {
		return showResources;
	}

	/**
	 * Show, greyed out, the resources each folder holds, to tell what is already there (true by default); false shows folders only
	 * 
	 * @param showResources
	 */
	@CustomComponentParameter(name = "showResources", type = CustomComponentParameter.Type.OPTIONAL)
	public void setShowResources(boolean showResources) {
		if (this.showResources != showResources) {
			this.showResources = showResources;
			getPropertyChangeSupport().firePropertyChange("showResources", !showResources, showResources);
			fireEditedObjectChanged();
		}
	}

	public boolean getHideResourceDirectories() {
		return hideResourceDirectories;
	}

	/**
	 * Hide the folders that are the directory of a resource (such as {@code Foo.fml/} or {@code Foo.fml.rt/}) or lie inside one: they are
	 * part of that resource, not places to put something. True by default.
	 * 
	 * @param hideResourceDirectories
	 */
	@CustomComponentParameter(name = "hideResourceDirectories", type = CustomComponentParameter.Type.OPTIONAL)
	public void setHideResourceDirectories(boolean hideResourceDirectories) {
		if (this.hideResourceDirectories != hideResourceDirectories) {
			this.hideResourceDirectories = hideResourceDirectories;
			getPropertyChangeSupport().firePropertyChange("hideResourceDirectories", !hideResourceDirectories, hideResourceDirectories);
			fireEditedObjectChanged();
		}
	}

	/**
	 * Tell if a folder is shown: always, unless resource directories are hidden and this folder is the directory of a resource or lies in
	 * one (used by RepositoryFolderSelector.fib)
	 * 
	 * @param folder
	 * @return
	 */
	public boolean isShownFolder(Object folder) {
		if (!hideResourceDirectories || !(folder instanceof RepositoryFolder)) {
			return true;
		}
		RepositoryFolder<?, ?> repositoryFolder = (RepositoryFolder<?, ?>) folder;
		if (repositoryFolder.getResourceRepository() == null || repositoryFolder.getResourceRepository().getResourceCenter() == null) {
			return true;
		}
		Set<Object> directories = resourceDirectories.computeIfAbsent(repositoryFolder.getResourceRepository().getResourceCenter(),
				FIBRepositoryFolderSelector::collectResourceDirectories);
		return !isInResourceDirectory(repositoryFolder, directories);
	}

	/**
	 * Return the directories of the resources of a resource center that are serialized in a directory of their own (such as
	 * {@code Foo.fml/} or {@code Foo.fml.rt/}), in a file system or in a jar
	 * 
	 * @param resourceCenter
	 * @return
	 */
	public static Set<Object> collectResourceDirectories(FlexoResourceCenter<?> resourceCenter) {
		Set<Object> returned = new HashSet<>();
		for (FlexoResource<?> resource : resourceCenter.getAllResources()) {
			Object directory = getResourceDirectory(resource);
			if (directory != null) {
				returned.add(directory);
			}
		}
		return returned;
	}

	/**
	 * Return the directory a resource is serialized in when it has one of its own (in a file system or in a jar), null otherwise
	 * 
	 * @param resource
	 * @return
	 */
	private static Object getResourceDirectory(FlexoResource<?> resource) {
		FlexoIODelegate<?> ioDelegate = resource.getIODelegate();
		if (ioDelegate instanceof DirectoryBasedIODelegate) {
			return ((DirectoryBasedIODelegate) ioDelegate).getDirectory();
		}
		if (ioDelegate instanceof DirectoryBasedJarIODelegate) {
			return ((DirectoryBasedJarIODelegate) ioDelegate).getDirectory();
		}
		return null;
	}

	/**
	 * Return the project resources of a resource center, by the directory that holds the directory of each project
	 * 
	 * @param resourceCenter
	 * @return
	 */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	public static Map<Object, List<FlexoProjectResource<?>>> collectProjectResources(FlexoResourceCenter<?> resourceCenter) {
		Map<Object, List<FlexoProjectResource<?>>> returned = new HashMap<>();
		for (FlexoResource<?> resource : resourceCenter.getAllResources()) {
			if (resource instanceof FlexoProjectResource) {
				Object directory = getResourceDirectory(resource);
				Object container = directory != null ? ((FlexoResourceCenter) resourceCenter).getContainer(directory) : null;
				if (container != null) {
					returned.computeIfAbsent(container, c -> new ArrayList<>()).add((FlexoProjectResource<?>) resource);
				}
			}
		}
		return returned;
	}

	/**
	 * Return, for the projects whose directory is in the supplied folder and that are open, the root folder of the same technology in the
	 * project: the project directory is hidden as a resource directory, the project is chosen through its own root folder. A closed project
	 * gives nothing (it has no root folder until it is opened, and choosing a folder does not open it).
	 * 
	 * @param folder
	 * @param projectResourcesByContainer
	 *            as returned by {@link #collectProjectResources(FlexoResourceCenter)}
	 * @return
	 */
	public static List<RepositoryFolder<?, ?>> getOpenProjectRootFolders(RepositoryFolder<?, ?> folder,
			Map<Object, List<FlexoProjectResource<?>>> projectResourcesByContainer) {
		List<FlexoProjectResource<?>> projectResourcesHere = folder.getSerializationArtefact() != null
				? projectResourcesByContainer.get(folder.getSerializationArtefact())
				: null;
		if (projectResourcesHere == null || !(folder.getResourceRepository() instanceof TechnologyAdapterResourceRepository)) {
			return Collections.emptyList();
		}
		TechnologyAdapter<?> technologyAdapter = ((TechnologyAdapterResourceRepository<?, ?, ?, ?>) folder.getResourceRepository())
				.getTechnologyAdapter();
		List<RepositoryFolder<?, ?>> returned = new ArrayList<>();
		for (FlexoProjectResource<?> projectResource : projectResourcesHere) {
			// Never load a project here: only the open ones are offered
			FlexoProject<?> project = projectResource.isLoaded() ? projectResource.getLoadedResourceData() : null;
			// Open: loaded, and registered as a resource center (a closed project is removed from them)
			boolean open = project != null && project.getServiceManager() != null
					&& project.getServiceManager().getResourceCenterService().getResourceCenters().contains(project);
			if (open && technologyAdapter != null && technologyAdapter.getGlobalRepository(project) != null
					&& technologyAdapter.getGlobalRepository(project).getRootFolder() != null) {
				returned.add(technologyAdapter.getGlobalRepository(project).getRootFolder());
			}
		}
		return returned;
	}

	/**
	 * Return the root folders of the open projects whose directory is in the supplied folder (used by RepositoryFolderSelector.fib), see
	 * {@link #getOpenProjectRootFolders(RepositoryFolder, Map)}
	 * 
	 * @param folder
	 * @return
	 */
	public List<RepositoryFolder<?, ?>> getOpenProjectRootFolders(Object folder) {
		if (!hideResourceDirectories || !(folder instanceof RepositoryFolder)) {
			return Collections.emptyList();
		}
		RepositoryFolder<?, ?> repositoryFolder = (RepositoryFolder<?, ?>) folder;
		if (repositoryFolder.getResourceRepository() == null || repositoryFolder.getResourceRepository().getResourceCenter() == null) {
			return Collections.emptyList();
		}
		return getOpenProjectRootFolders(repositoryFolder, projectResources
				.computeIfAbsent(repositoryFolder.getResourceRepository().getResourceCenter(), FIBRepositoryFolderSelector::collectProjectResources));
	}

	/**
	 * Tell if a folder is one of the supplied resource directories, or lies inside one.<br>
	 * The root folder of a resource center is never one: a project opened on its own lists its own project resource, whose directory is
	 * the root of the project.
	 * 
	 * @param folder
	 * @param resourceDirectories
	 *            as returned by {@link #collectResourceDirectories(FlexoResourceCenter)}
	 * @return
	 */
	public static boolean isInResourceDirectory(RepositoryFolder<?, ?> folder, Set<Object> resourceDirectories) {
		for (RepositoryFolder<?, ?> current = folder; current != null && !current.isRootFolder(); current = current.getParentFolder()) {
			if (current.getSerializationArtefact() != null && resourceDirectories.contains(current.getSerializationArtefact())) {
				return true;
			}
		}
		return false;
	}

	@Override
	protected boolean isAcceptableValue(Object o) {
		if (super.isAcceptableValue(o)) {
			if (o instanceof RepositoryFolder) {
				if (!isShownFolder(o)) {
					return false;
				}
				if (getTechnologyAdapter() != null) {
					if (((RepositoryFolder<?, ?>) o).getResourceRepository() instanceof TechnologyAdapterResourceRepository) {
						TechnologyAdapterResourceRepository<?, ?, ?, ?> repo = (TechnologyAdapterResourceRepository<?, ?, ?, ?>) ((RepositoryFolder<?, ?>) o)
								.getResourceRepository();
						return repo.getTechnologyAdapter() == getTechnologyAdapter();
					}
					else {
						return false;
					}
				}
				if (getResourceDataClass() != null) {
					return getResourceDataClass()
							.isAssignableFrom((((RepositoryFolder<?, ?>) o).getResourceRepository()).getResourceDataClass());
				}
				return true;
			}
		}
		return false;
	}
}
