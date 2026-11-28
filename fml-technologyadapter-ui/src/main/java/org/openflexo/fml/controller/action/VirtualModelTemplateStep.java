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

import org.openflexo.ApplicationContext;
import org.openflexo.components.wizard.FlexoWizard;
import org.openflexo.components.wizard.WizardStep;
import org.openflexo.foundation.fml.action.template.VirtualModelTemplate;
import org.openflexo.localization.LocalizedDelegate;
import org.openflexo.view.controller.TechnologyAdapterController;

/**
 * Base of a wizard step configuring a {@link VirtualModelTemplate}, made by
 * {@link TechnologyAdapterController#makeVirtualModelTemplateSteps(VirtualModelTemplate, FlexoWizard)} and inserted in the wizard
 * creating a VirtualModel.<br>
 * A step that adds other steps (a transitional step) inserts them right after itself with {@link #insertStepAfter(WizardStep)}, so that
 * they come before the generic steps of the wizard.
 * 
 * @author sylvain
 *
 * @param <T>
 *            the type of template
 */
public abstract class VirtualModelTemplateStep<T extends VirtualModelTemplate<?>> extends WizardStep {

	private final T template;
	private final FlexoWizard flexoWizard;

	protected VirtualModelTemplateStep(T template, FlexoWizard wizard) {
		this.template = template;
		this.flexoWizard = wizard;
	}

	public T getTemplate() {
		return template;
	}

	/**
	 * The dictionary of the technology adapter offering the template
	 */
	public LocalizedDelegate getLocales() {
		return template.getLocales();
	}

	public ApplicationContext getServiceManager() {
		return flexoWizard.getController().getApplicationContext();
	}

	public FlexoWizard getFlexoWizard() {
		return flexoWizard;
	}

	/**
	 * Insert a step right after this one (after the steps already inserted by this one, when called several times in a row)
	 */
	protected void insertStepAfter(WizardStep step, int offset) {
		flexoWizard.addStep(flexoWizard.getSteps().indexOf(this) + 1 + offset, step);
	}

	protected void insertStepAfter(WizardStep step) {
		insertStepAfter(step, 0);
	}

	protected void removeInsertedStep(WizardStep step) {
		flexoWizard.removeStep(step);
	}

	/**
	 * Tell the template is valid, or show its error message
	 */
	protected boolean checkTemplate() {
		String message = template.getConfigurationErrorMessage();
		if (message != null) {
			setIssueMessage(message, IssueMessageType.ERROR);
			return false;
		}
		return true;
	}
}
