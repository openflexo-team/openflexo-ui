/**
 * 
 * Copyright (c) 2026, Openflexo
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



package org.openflexo.fml.controller.action;

import java.awt.Dimension;
import java.awt.Image;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;

import org.openflexo.ApplicationContext;
import org.openflexo.components.wizard.FlexoActionWizard;
import org.openflexo.components.wizard.WizardStep;
import org.openflexo.foundation.InnerResourceData;
import org.openflexo.foundation.OpenflexoRuntimeException;
import org.openflexo.foundation.fml.action.CreateElementImport;
import org.openflexo.foundation.resource.ITechnologySpecificFlexoResourceFactory;
import org.openflexo.foundation.resource.ResourceData;
import org.openflexo.foundation.resource.ResourceLoadingCancelledException;
import org.openflexo.foundation.technologyadapter.TechnologyAdapter;
import org.openflexo.foundation.technologyadapter.TechnologyAdapterResource;
import org.openflexo.gina.annotation.FIBPanel;
import org.openflexo.icon.IconFactory;
import org.openflexo.icon.IconLibrary;
import org.openflexo.rm.Resource;
import org.openflexo.view.controller.ElementSelection;
import org.openflexo.view.controller.ElementSelectorDescriptor;
import org.openflexo.view.controller.FlexoController;
import org.openflexo.view.controller.TechnologyAdapterController;

/**
 * The wizard of {@link CreateElementImport}: the technology, the type of resource, the resource, the element chosen with a selector that
 * the technology adapter declares for that type of resource ({@link TechnologyAdapterController#registerElementSelector}), and the
 * aliases
 * 
 * @author sylvain
 *
 */
public class CreateElementImportWizard extends FlexoActionWizard<CreateElementImport> {

	private static final Logger logger = Logger.getLogger(CreateElementImportWizard.class.getPackage().getName());

	private static final Dimension DIMENSIONS = new Dimension(700, 550);

	private final DescribeElementImport describeElementImport;

	public CreateElementImportWizard(CreateElementImport action, FlexoController controller) {
		super(action, controller);
		addStep(describeElementImport = new DescribeElementImport());
	}

	@Override
	public String getWizardTitle() {
		return getAction().getLocales().localizedForKey("import_an_element");
	}

	@Override
	public Image getDefaultPageImage() {
		// The import marker on the platform icon, as a wizard page expects 64 pixels: the element is not a compilation unit
		return IconFactory.getImageIcon(IconLibrary.OPENFLEXO_NOTEXT_64, IconLibrary.BIG_IMPORT_MARKER).getImage();
	}

	public DescribeElementImport getDescribeElementImport() {
		return describeElementImport;
	}

	@Override
	public Dimension getPreferredSize() {
		return DIMENSIONS;
	}

	/**
	 * @return the controller of the supplied technology adapter, null when it has none
	 */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	private TechnologyAdapterController<?> getTechnologyAdapterController(TechnologyAdapter<?> technologyAdapter) {
		if (technologyAdapter == null || getController().getApplicationContext().getTechnologyAdapterControllerService() == null) {
			return null;
		}
		return (TechnologyAdapterController<?>) getController().getApplicationContext().getTechnologyAdapterControllerService()
				.getTechnologyAdapterController((TechnologyAdapter) technologyAdapter);
	}

	/**
	 * The only step: the technology, the type of resource, the resource, the element and the aliases.
	 * <p>
	 * It is also the {@link ElementSelection} given to the component of the selector of the technology adapter.
	 */
	@FIBPanel("Fib/Wizard/CreateFMLElement/DescribeElementImport.fib")
	public class DescribeElementImport extends WizardStep implements ElementSelection {

		private ElementSelectorDescriptor elementSelector;
		private String loadingError;

		public ApplicationContext getServiceManager() {
			return getController().getApplicationContext();
		}

		public CreateElementImport getAction() {
			return CreateElementImportWizard.this.getAction();
		}

		@Override
		public String getTitle() {
			return getAction().getLocales().localizedForKey("describe_element_import");
		}

		@Override
		public boolean isValid() {
			if (loadingError != null) {
				setIssueMessage(loadingError, IssueMessageType.ERROR);
				return false;
			}
			if (getResourceType() != null && getElementSelectors().isEmpty()) {
				setIssueMessage(getAction().getLocales().localizedForKey("no_element_selector_for_this_resource"), IssueMessageType.ERROR);
				return false;
			}
			String reason = getAction().getInvalidityReason();
			if (reason != null) {
				setIssueMessage(getAction().getLocales().localizedForKey(reason), IssueMessageType.ERROR);
				return false;
			}
			return true;
		}

		/**
		 * @return the activated technology adapters that declare at least one selector of elements
		 */
		public List<TechnologyAdapter<?>> getAvailableTechnologyAdapters() {
			List<TechnologyAdapter<?>> returned = new ArrayList<>();
			for (TechnologyAdapter<?> ta : getServiceManager().getTechnologyAdapterService().getTechnologyAdapters()) {
				TechnologyAdapterController<?> tac = getTechnologyAdapterController(ta);
				if (ta.isActivated() && tac != null && !tac.getElementSelectors().isEmpty()) {
					returned.add(ta);
				}
			}
			return returned;
		}

		public TechnologyAdapter<?> getTechnologyAdapter() {
			return getAction().getTechnologyAdapter();
		}

		public void setTechnologyAdapter(TechnologyAdapter<?> technologyAdapter) {
			if (getTechnologyAdapter() != technologyAdapter) {
				TechnologyAdapter<?> oldValue = getTechnologyAdapter();
				getAction().setTechnologyAdapter(technologyAdapter);
				getPropertyChangeSupport().firePropertyChange("technologyAdapter", oldValue, technologyAdapter);
				getPropertyChangeSupport().firePropertyChange("availableResourceTypes", null, getAvailableResourceTypes());
				List<Class<? extends TechnologyAdapterResource<?, ?>>> types = getAvailableResourceTypes();
				if (getResourceType() == null || !types.contains(getResourceType())) {
					setResourceType(types.isEmpty() ? null : types.get(0));
				}
				checkValidity();
			}
		}

		/**
		 * @return the types of resource of the chosen technology (its resource factories) for which a selector of elements is declared
		 */
		public List<Class<? extends TechnologyAdapterResource<?, ?>>> getAvailableResourceTypes() {
			TechnologyAdapterController<?> tac = getTechnologyAdapterController(getTechnologyAdapter());
			if (tac == null) {
				return Collections.emptyList();
			}
			List<Class<? extends TechnologyAdapterResource<?, ?>>> returned = new ArrayList<>();
			for (Class<? extends TechnologyAdapterResource<?, ?>> type : getAction().getAvailableResourceTypes()) {
				if (!tac.getElementSelectors(type).isEmpty()) {
					returned.add(type);
				}
			}
			return returned;
		}

		public Class<? extends TechnologyAdapterResource<?, ?>> getResourceType() {
			return getAction().getResourceType();
		}

		public void setResourceType(Class<? extends TechnologyAdapterResource<?, ?>> resourceType) {
			if (getResourceType() != resourceType) {
				Class<? extends TechnologyAdapterResource<?, ?>> oldValue = getResourceType();
				TechnologyAdapterResource<?, ?> oldResource = getResource();
				getAction().setResourceType(resourceType);
				getPropertyChangeSupport().firePropertyChange("resourceType", oldValue, resourceType);
				getPropertyChangeSupport().firePropertyChange("resourceDataClass", null, getResourceDataClass());
				getPropertyChangeSupport().firePropertyChange("elementSelectors", null, getElementSelectors());
				List<ElementSelectorDescriptor> selectors = getElementSelectors();
				setElementSelector(selectors.isEmpty() ? null : selectors.get(0));
				if (oldResource != getResource()) {
					resourceChanged(oldResource);
				}
				checkValidity();
			}
		}

		/**
		 * @return the class of the data of the resources of the chosen type (given by the resource factory of the technology), with which
		 *         the resource selector filters the resources
		 */
		@SuppressWarnings("unchecked")
		public Class<? extends ResourceData<?>> getResourceDataClass() {
			if (getTechnologyAdapter() == null || getResourceType() == null) {
				return null;
			}
			for (ITechnologySpecificFlexoResourceFactory<?, ?, ?> factory : getTechnologyAdapter().getResourceFactories()) {
				if (getResourceType().equals(factory.getResourceClass())) {
					return (Class<? extends ResourceData<?>>) factory.getResourceDataClass();
				}
			}
			return null;
		}

		public TechnologyAdapterResource<?, ?> getResource() {
			return getAction().getResource();
		}

		public void setResource(TechnologyAdapterResource<?, ?> resource) {
			if (resource != null && getResourceType() != null && !getResourceType().isInstance(resource)) {
				// The selector filters on the class of the data, which another type of resource may share
				resource = null;
			}
			if (getResource() != resource) {
				TechnologyAdapterResource<?, ?> oldValue = getResource();
				getAction().setResource(resource);
				resourceChanged(oldValue);
				checkValidity();
			}
		}

		/**
		 * The resource changed: load it (its elements are shown by the selector)
		 */
		private void resourceChanged(TechnologyAdapterResource<?, ?> oldValue) {
			loadingError = null;
			TechnologyAdapterResource<?, ?> resource = getResource();
			if (resource != null && !resource.isLoaded()) {
				try {
					resource.getResourceData();
				} catch (FileNotFoundException | ResourceLoadingCancelledException | OpenflexoRuntimeException e) {
					logger.warning("Cannot load " + resource.getURI() + ": " + e);
					loadingError = getAction().getLocales().localizedForKey("cannot_load_this_resource");
				}
			}
			getPropertyChangeSupport().firePropertyChange("resource", oldValue, resource);
			getPropertyChangeSupport().firePropertyChange("resourceData", null, getResourceData());
			getPropertyChangeSupport().firePropertyChange("resourceAlias", null, getResourceAlias());
			getPropertyChangeSupport().firePropertyChange("resourceAliasEditable", null, isResourceAliasEditable());
			getPropertyChangeSupport().firePropertyChange("element", null, getElement());
			getPropertyChangeSupport().firePropertyChange("alias", null, getAlias());
		}

		/**
		 * @return the selectors of elements that the technology adapter declares for the chosen type of resource
		 */
		public List<ElementSelectorDescriptor> getElementSelectors() {
			TechnologyAdapterController<?> tac = getTechnologyAdapterController(getTechnologyAdapter());
			if (tac == null || getResourceType() == null) {
				return Collections.emptyList();
			}
			return tac.getElementSelectors(getResourceType());
		}

		public ElementSelectorDescriptor getElementSelector() {
			return elementSelector;
		}

		/**
		 * Sets the selector shown. The element is reset unless that selector selects it.
		 */
		public void setElementSelector(ElementSelectorDescriptor elementSelector) {
			if (this.elementSelector != elementSelector) {
				ElementSelectorDescriptor oldValue = this.elementSelector;
				Resource oldFile = getSelectorComponentFile();
				this.elementSelector = elementSelector;
				getPropertyChangeSupport().firePropertyChange("elementSelector", oldValue, elementSelector);
				getPropertyChangeSupport().firePropertyChange("selectorComponentFile", oldFile, getSelectorComponentFile());
				if (getElement() != null && (elementSelector == null || !elementSelector.accepts(getElement()))) {
					setElement(null);
				}
				checkValidity();
			}
		}

		/**
		 * @return the {@code .fib} of the chosen selector, shown in the step with this step as data
		 */
		public Resource getSelectorComponentFile() {
			return elementSelector != null ? elementSelector.getComponentFile() : null;
		}

		@Override
		public Object getResourceData() {
			if (getResource() != null && getResource().isLoaded()) {
				return getResource().getLoadedResourceData();
			}
			return null;
		}

		@Override
		public InnerResourceData<?> getElement() {
			return getAction().getElement();
		}

		/**
		 * Sets the element, from the selector. An object that is not an element the chosen selector selects is ignored.
		 */
		@Override
		public void setElement(Object element) {
			InnerResourceData<?> newElement = null;
			if (element instanceof InnerResourceData && elementSelector != null && elementSelector.accepts(element)) {
				newElement = (InnerResourceData<?>) element;
			}
			if (getElement() != newElement) {
				InnerResourceData<?> oldValue = getElement();
				String oldAlias = getAlias();
				getAction().setElement(newElement);
				getPropertyChangeSupport().firePropertyChange("element", oldValue, newElement);
				getPropertyChangeSupport().firePropertyChange("alias", oldAlias, getAlias());
				checkValidity();
			}
		}

		public String getResourceAlias() {
			return getAction().getResourceAlias();
		}

		public void setResourceAlias(String resourceAlias) {
			String oldValue = getResourceAlias();
			getAction().setResourceAlias(resourceAlias);
			if (oldValue == null ? getResourceAlias() != null : !oldValue.equals(getResourceAlias())) {
				getPropertyChangeSupport().firePropertyChange("resourceAlias", oldValue, getResourceAlias());
				checkValidity();
			}
		}

		/**
		 * @return false when the unit already imports the resource under an alias, which is kept
		 */
		public boolean isResourceAliasEditable() {
			return getAction().isResourceAliasEditable();
		}

		/**
		 * The check box of the step: an alias is declared for the element, the opposite of an anonymous import
		 */
		public boolean getDeclareAlias() {
			return !getAction().isAnonymous();
		}

		public void setDeclareAlias(boolean declareAlias) {
			if (getDeclareAlias() != declareAlias) {
				getAction().setAnonymous(!declareAlias);
				getPropertyChangeSupport().firePropertyChange("declareAlias", !declareAlias, declareAlias);
				checkValidity();
			}
		}

		public String getAlias() {
			return getAction().getAlias();
		}

		public void setAlias(String alias) {
			String oldValue = getAlias();
			getAction().setAlias(alias);
			if (oldValue == null ? getAlias() != null : !oldValue.equals(getAlias())) {
				getPropertyChangeSupport().firePropertyChange("alias", oldValue, getAlias());
				checkValidity();
			}
		}

	}

}
