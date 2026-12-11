/**
 * 
 * Copyright (c) 2014, Openflexo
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

import org.openflexo.ApplicationContext;
import org.openflexo.components.wizard.FlexoActionWizard;
import org.openflexo.components.wizard.WizardStep;
import org.openflexo.foundation.fml.VirtualModelLibrary;
import org.openflexo.foundation.fml.action.CreateVirtualModelImport;
import org.openflexo.foundation.fml.rm.CompilationUnitResource;
import org.openflexo.gina.annotation.FIBPanel;
import org.openflexo.icon.FMLIconLibrary;
import org.openflexo.icon.IconFactory;
import org.openflexo.icon.IconLibrary;
import org.openflexo.view.controller.FlexoController;

/**
 * Wizard of {@link CreateVirtualModelImport}: choose the VirtualModel to import and its alias
 * 
 * @author sylvain
 *
 */
public class CreateVirtualModelImportWizard extends FlexoActionWizard<CreateVirtualModelImport> {

	private static final Dimension DIMENSIONS = new Dimension(600, 300);

	private final DescribeVirtualModelImport describeVirtualModelImport;

	public CreateVirtualModelImportWizard(CreateVirtualModelImport action, FlexoController controller) {
		super(action, controller);
		addStep(describeVirtualModelImport = new DescribeVirtualModelImport());
	}

	@Override
	public String getWizardTitle() {
		return getAction().getLocales().localizedForKey("import_a_virtual_model");
	}

	@Override
	public Image getDefaultPageImage() {
		return IconFactory.getImageIcon(FMLIconLibrary.VIRTUAL_MODEL_BIG_ICON, IconLibrary.BIG_NEW_MARKER).getImage();
	}

	public DescribeVirtualModelImport getDescribeVirtualModelImport() {
		return describeVirtualModelImport;
	}

	@Override
	public Dimension getPreferredSize() {
		return DIMENSIONS;
	}

	/**
	 * The only step: the VirtualModel to import (top-level or contained), and its alias unless the import is anonymous
	 */
	@FIBPanel("Fib/Wizard/CreateFMLElement/DescribeVirtualModelImport.fib")
	public class DescribeVirtualModelImport extends WizardStep {

		public ApplicationContext getServiceManager() {
			return getController().getApplicationContext();
		}

		public CreateVirtualModelImport getAction() {
			return CreateVirtualModelImportWizard.this.getAction();
		}

		public VirtualModelLibrary getVirtualModelLibrary() {
			return getServiceManager().getVirtualModelLibrary();
		}

		@Override
		public String getTitle() {
			return getAction().getLocales().localizedForKey("describe_virtual_model_import");
		}

		@Override
		public boolean isValid() {
			String reason = getAction().getInvalidityReason();
			if (reason != null) {
				setIssueMessage(getAction().getLocales().localizedForKey(reason), IssueMessageType.ERROR);
				return false;
			}
			return true;
		}

		public CompilationUnitResource getImportedResource() {
			return getAction().getImportedResource();
		}

		public void setImportedResource(CompilationUnitResource importedResource) {
			if (getImportedResource() != importedResource) {
				CompilationUnitResource oldValue = getImportedResource();
				String oldAlias = getAlias();
				getAction().setImportedResource(importedResource);
				getPropertyChangeSupport().firePropertyChange("importedResource", oldValue, importedResource);
				getPropertyChangeSupport().firePropertyChange("alias", oldAlias, getAlias());
				checkValidity();
			}
		}

		/**
		 * The check box of the step: an alias is declared, the opposite of an anonymous import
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
