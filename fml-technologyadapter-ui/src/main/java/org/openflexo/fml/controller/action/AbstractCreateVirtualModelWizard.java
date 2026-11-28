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

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import org.openflexo.components.wizard.WizardStep;
import org.openflexo.foundation.fml.VirtualModel;
import org.openflexo.foundation.fml.action.AbstractCreateVirtualModel;
import org.openflexo.foundation.fml.action.CreateContainedVirtualModel;
import org.openflexo.foundation.fml.action.CreateFlexoConcept;
import org.openflexo.foundation.fml.action.CreateTopLevelVirtualModel;
import org.openflexo.foundation.fml.action.template.VirtualModelTemplate;
import org.openflexo.foundation.technologyadapter.TechnologyAdapter;
import org.openflexo.view.controller.TechnologyAdapterController;
import org.openflexo.view.controller.FlexoController;

/**
 * Common stuff for wizards of {@link AbstractCreateVirtualModel} action
 * 
 * @author sylvain
 *
 * @param <A>
 * @see CreateFlexoConcept
 * @see CreateContainedVirtualModel
 * @see CreateTopLevelVirtualModel
 */
public abstract class AbstractCreateVirtualModelWizard<A extends AbstractCreateVirtualModel<?, ?, ?>>
		extends AbstractCreateFlexoConceptWizard<A> {

	@SuppressWarnings("unused")
	private static final Logger logger = Logger.getLogger(AbstractCreateVirtualModelWizard.class.getPackage().getName());

	public AbstractCreateVirtualModelWizard(A action, FlexoController controller) {
		super(action, controller);
	}

	public abstract VirtualModel getContainerVirtualModel();

	/**
	 * A choice offered by the first step: a plain VirtualModel (no template) or one of the templates available for the action
	 */
	public static class TemplateChoice {
		private final VirtualModelTemplate<?> template;
		private final String name;

		public TemplateChoice(VirtualModelTemplate<?> template, String name) {
			this.template = template;
			this.name = name;
		}

		public VirtualModelTemplate<?> getTemplate() {
			return template;
		}

		public String getName() {
			return name;
		}

		@Override
		public String toString() {
			return name;
		}
	}

	/**
	 * Base of the step describing the new VirtualModel: name, URI, description, and the choice of a template (only shown when templates
	 * are available).<br>
	 * When a template is chosen, the step is transitional: going next inserts the steps configuring the template (given by the
	 * {@link TechnologyAdapterController} of its technology adapter) right after this step, going back removes them.
	 */
	public abstract class AbstractDescribeVirtualModel extends WizardStep {

		private List<TemplateChoice> templateChoices;
		private final List<WizardStep> templateSteps = new ArrayList<>();

		public A getAction() {
			return AbstractCreateVirtualModelWizard.this.getAction();
		}

		public boolean getHasTemplates() {
			return !getAction().getAvailableTemplates().isEmpty();
		}

		public List<TemplateChoice> getTemplateChoices() {
			if (templateChoices == null) {
				templateChoices = new ArrayList<>();
				templateChoices.add(new TemplateChoice(null, getAction().getLocales().localizedForKey("plain_virtual_model")));
				for (VirtualModelTemplate<?> template : getAction().getAvailableTemplates()) {
					templateChoices.add(new TemplateChoice(template, template.getName()));
				}
			}
			return templateChoices;
		}

		public TemplateChoice getTemplateChoice() {
			for (TemplateChoice choice : getTemplateChoices()) {
				if (choice.getTemplate() == getAction().getTemplate()) {
					return choice;
				}
			}
			return null;
		}

		public void setTemplateChoice(TemplateChoice templateChoice) {
			VirtualModelTemplate<?> template = templateChoice != null ? templateChoice.getTemplate() : null;
			if (template != getAction().getTemplate()) {
				TemplateChoice oldValue = getTemplateChoice();
				getAction().setTemplate(template);
				getPropertyChangeSupport().firePropertyChange("templateChoice", oldValue, templateChoice);
				getPropertyChangeSupport().firePropertyChange("templateDescription", null, getTemplateDescription());
				checkValidity();
				AbstractCreateVirtualModelWizard.this.updateStatus();
			}
		}

		public String getTemplateDescription() {
			return getAction().getTemplate() != null ? getAction().getTemplate().getDescription() : null;
		}

		@Override
		public boolean isTransitionalStep() {
			return getAction().getTemplate() != null;
		}

		@Override
		public void performTransition() {
			super.performTransition();
			removeTemplateSteps();
			VirtualModelTemplate<?> template = getAction().getTemplate();
			if (template == null) {
				return;
			}
			TechnologyAdapterController<?> tac = getTechnologyAdapterController(template);
			if (tac == null) {
				return;
			}
			int index = getSteps().indexOf(this) + 1;
			for (WizardStep step : tac.makeVirtualModelTemplateSteps(template, AbstractCreateVirtualModelWizard.this)) {
				addStep(index++, step);
				templateSteps.add(step);
			}
		}

		@Override
		public void discardTransition() {
			super.discardTransition();
			removeTemplateSteps();
		}

		private <TA extends TechnologyAdapter<TA>> TechnologyAdapterController<TA> getTechnologyAdapterController(
				VirtualModelTemplate<TA> template) {
			return getController().getApplicationContext().getTechnologyAdapterControllerService()
					.getTechnologyAdapterController(template.getTechnologyAdapter());
		}

		private void removeTemplateSteps() {
			for (WizardStep step : templateSteps) {
				removeStep(step);
			}
			templateSteps.clear();
		}
	}

}
