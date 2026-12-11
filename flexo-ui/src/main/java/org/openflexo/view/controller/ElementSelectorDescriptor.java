/**
 * 
 * Copyright (c) 2026, Openflexo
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

package org.openflexo.view.controller;

import org.openflexo.foundation.InnerResourceData;
import org.openflexo.foundation.resource.FlexoResource;
import org.openflexo.foundation.technologyadapter.TechnologyAdapterResource;
import org.openflexo.rm.Resource;

/**
 * A selector of the elements of a kind of resource, declared by a technology adapter controller
 * ({@link TechnologyAdapterController#registerElementSelector}): for instance the selector of the individuals of an OWL ontology.
 * <p>
 * Its component is a {@code .fib} whose data is an {@link ElementSelection}: it shows the elements of
 * {@link ElementSelection#getResourceData()} and sets {@link ElementSelection#setElement(Object)}. Used wherever an element of a resource
 * of any technology must be chosen (the import of an element in FML).
 * 
 * @author sylvain
 *
 */
public class ElementSelectorDescriptor {

	private final TechnologyAdapterController<?> technologyAdapterController;
	private final Class<? extends TechnologyAdapterResource<?, ?>> resourceType;
	private final String labelKey;
	private final Class<? extends InnerResourceData<?>> elementType;
	private final Resource componentFile;

	ElementSelectorDescriptor(TechnologyAdapterController<?> technologyAdapterController,
			Class<? extends TechnologyAdapterResource<?, ?>> resourceType, String labelKey, Class<? extends InnerResourceData<?>> elementType,
			Resource componentFile) {
		this.technologyAdapterController = technologyAdapterController;
		this.resourceType = resourceType;
		this.labelKey = labelKey;
		this.elementType = elementType;
		this.componentFile = componentFile;
	}

	public TechnologyAdapterController<?> getTechnologyAdapterController() {
		return technologyAdapterController;
	}

	/**
	 * @return the kind of resource whose elements this selector shows
	 */
	public Class<? extends TechnologyAdapterResource<?, ?>> getResourceType() {
		return resourceType;
	}

	/**
	 * @return the key of the name of this selector, in the dictionary of its technology adapter
	 */
	public String getLabelKey() {
		return labelKey;
	}

	/**
	 * @return the name of this selector, localized in the dictionary of its technology adapter
	 */
	public String getLabel() {
		return technologyAdapterController.getLocales().localizedForKey(labelKey);
	}

	/**
	 * @return the type of the elements this selector selects
	 */
	public Class<? extends InnerResourceData<?>> getElementType() {
		return elementType;
	}

	/**
	 * @return the {@code .fib} showing the selector, whose data is an {@link ElementSelection}
	 */
	public Resource getComponentFile() {
		return componentFile;
	}

	/**
	 * @return true when this selector shows the elements of the resources of the supplied type (a type of resource of the technology,
	 *         see TechnologyAdapter.getAvailableResourceTypes())
	 */
	public boolean isApplicable(Class<?> aResourceType) {
		return aResourceType != null && resourceType.isAssignableFrom(aResourceType);
	}

	/**
	 * @return true when this selector shows the elements of the supplied resource
	 */
	public boolean isApplicable(FlexoResource<?> resource) {
		return resourceType.isInstance(resource);
	}

	/**
	 * @return true when the supplied object is an element this selector selects
	 */
	public boolean accepts(Object element) {
		return elementType.isInstance(element);
	}

	@Override
	public String toString() {
		return "ElementSelectorDescriptor(" + labelKey + "," + resourceType.getSimpleName() + ")";
	}

}
