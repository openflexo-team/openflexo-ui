/**
 * 
 * Copyright (c) 2013-2014, Openflexo
 * Copyright (c) 2011-2012, AgileBirds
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

package org.openflexo.selection;

import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Hashtable;
import java.util.List;
import java.util.Vector;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.SwingUtilities;

import org.openflexo.connie.type.TypeUtils;
import org.openflexo.foundation.FlexoEditor;
import org.openflexo.foundation.FlexoObject;
import org.openflexo.foundation.action.ActionGroup;
import org.openflexo.foundation.action.ActionMenu;
import org.openflexo.foundation.action.FlexoAction;
import org.openflexo.foundation.action.FlexoActionFactory;
import org.openflexo.foundation.fml.ActionScheme;
import org.openflexo.foundation.fml.DeletionScheme;
import org.openflexo.foundation.fml.FlexoConcept;
import org.openflexo.foundation.fml.NavigationScheme;
import org.openflexo.foundation.fml.Visibility;
import org.openflexo.foundation.fml.rt.FlexoConceptInstance;
import org.openflexo.foundation.fml.rt.VirtualModelInstance;
import org.openflexo.foundation.fml.rt.action.ActionSchemeActionFactory;
import org.openflexo.foundation.fml.rt.action.DeletionSchemeActionFactory;
import org.openflexo.foundation.fml.rt.action.NavigationSchemeActionFactory;
import org.openflexo.foundation.fml.rt.action.SynchronizationSchemeActionFactory;
import org.openflexo.view.controller.FlexoController;
import org.openflexo.view.controller.action.MenuItemAction;

public class ContextualMenuManager {

	protected static final Logger logger = Logger.getLogger(ContextualMenuManager.class.getPackage().getName());

	private static final MenuFilter ALL = new MenuFilter() {

		@Override
		public boolean acceptActionType(FlexoActionFactory<?, ?, ?> actionType) {
			return true;
		}
	};

	private final SelectionManager _selectionManager;

	private boolean _isPopupMenuDisplayed = false;

	private boolean _isPopupTriggering = false;

	private Component _invoker = null;

	private final FlexoController controller;

	public ContextualMenuManager(SelectionManager selectionManager, FlexoController controller) {
		super();
		_selectionManager = selectionManager;
		this.controller = controller;
	}

	public FlexoEditor getEditor() {
		return controller.getEditor();
	}

	public void processMousePressed(MouseEvent e) {
		resetContextualMenuTriggering();
		_isPopupTriggering = e.isPopupTrigger() || e.getButton() == MouseEvent.BUTTON3;

		if (e.getSource() instanceof Component) {
			_invoker = (Component) e.getSource();
			if (_isPopupTriggering) {

				// Return now when no selection manager defined
				if (_selectionManager == null) {
					return;
				}

				// Unused boolean isCtrlDown = (e.getModifiersEx() & FlexoCst.MULTI_SELECTION_MASK) == FlexoCst.MULTI_SELECTION_MASK;

			}
		}
	}

	public void processMouseReleased(MouseEvent e) {
		_isPopupTriggering = _isPopupTriggering || e.isPopupTrigger();

		if (_isPopupTriggering) {
			if (e.getSource() == _invoker /* && (hasSelection()) */) {
				displayPopupMenu((Component) e.getSource(), e);
				e.consume();
				resetContextualMenuTriggering();
			}
		}
	}

	public void processMouseMoved(MouseEvent e) {
		if (_isPopupMenuDisplayed && controller.getApplicationContext().getPresentationPreferences().getCloseOnMouseOut()) {
			Rectangle menuBounds = _popupMenu.getBounds();
			menuBounds.width = menuBounds.width + 40;
			menuBounds.height = menuBounds.height + 40;
			menuBounds.x = menuBounds.x - 20;
			menuBounds.y = menuBounds.y - 20;
			if (e.getSource() instanceof Component) {
				Point pointRelatingToMenu = SwingUtilities.convertPoint((Component) e.getSource(), e.getPoint(), _popupMenu);
				// logger.info ("event="+e);
				// logger.info ("pointRelatingToMenu="+pointRelatingToMenu);
				if (!menuBounds.contains(pointRelatingToMenu)) {
					// Mouse leaves menu
					hidePopupMenu();
				}
			}
		}
	}

	public void resetContextualMenuTriggering() {
		_isPopupTriggering = false;
		_invoker = null;
	}

	// ==========================================================================
	// ============================= Filters ===================================
	// ==========================================================================

	public boolean acceptAction(FlexoActionFactory<?, ?, ?> action) {
		// override this method to exclude some actions.
		return true;
	}

	@SuppressWarnings("unchecked")
	public <A extends FlexoAction<A, T1, T2>, T1 extends FlexoObject, T2 extends FlexoObject> List<FlexoActionFactory<A, T1, T2>> getActionTypesWithAddType(
			FlexoObject focusedObject, Vector<? extends FlexoObject> globalSelection) {
		List<FlexoActionFactory<A, T1, T2>> returned = new ArrayList<>();
		if (getEditor() == null) {
			return returned;
		}
		for (FlexoActionFactory<?, ?, ?> actionType : focusedObject.getActionList()) {
			if (TypeUtils.isAssignableTo(focusedObject, actionType.getFocusedObjectType())
					&& (globalSelection == null || TypeUtils.isAssignableTo(globalSelection, actionType.getGlobalSelectionType()))) {
				FlexoActionFactory<A, T1, T2> cast = (FlexoActionFactory<A, T1, T2>) actionType;
				if (cast.getActionCategory() == FlexoActionFactory.ADD_ACTION_TYPE) {
					if (getEditor().isActionVisible(cast, (T1) focusedObject, (Vector<T2>) globalSelection)) {
						if (getEditor().isActionEnabled(cast, (T1) focusedObject, (Vector<T2>) globalSelection)) {
							returned.add(cast);
						}
					}
				}
			}
		}
		return returned;
	}

	@SuppressWarnings("unchecked")
	public <A extends FlexoAction<A, T1, T2>, T1 extends FlexoObject, T2 extends FlexoObject> List<FlexoActionFactory<A, T1, T2>> getActionTypesWithDeleteType(
			FlexoObject focusedObject, Vector<? extends FlexoObject> globalSelection) {
		List<FlexoActionFactory<A, T1, T2>> returned = new ArrayList<>();
		if (getEditor() == null) {
			return returned;
		}
		for (FlexoActionFactory<?, ?, ?> actionType : focusedObject.getActionList()) {
			if (TypeUtils.isAssignableTo(focusedObject, actionType.getFocusedObjectType())
					&& (globalSelection == null || TypeUtils.isAssignableTo(globalSelection, actionType.getGlobalSelectionType()))) {
				FlexoActionFactory<A, T1, T2> cast = (FlexoActionFactory<A, T1, T2>) actionType;
				if (cast.getActionCategory() == FlexoActionFactory.DELETE_ACTION_TYPE) {
					if (getEditor().isActionVisible(cast, (T1) focusedObject, (Vector<T2>) globalSelection)) {
						if (getEditor().isActionEnabled(cast, (T1) focusedObject, (Vector<T2>) globalSelection)) {
							returned.add(cast);
						}
					}
				}
			}
		}
		return returned;

	}

	// ==========================================================================
	// ============================= Jpopup ===================================
	// ==========================================================================

	public void displayPopupMenu(Component invoker, MouseEvent e) {
		_invoker = invoker;
	}

	public void hidePopupMenu() {
		if (logger.isLoggable(Level.FINE)) {
			logger.fine("hidePopupMenu()");
		}
		resetContextualMenuTriggering();
		_popupMenu.setVisible(false);
		_isPopupMenuDisplayed = false;
		_popupMenu = null;
	}

	public JPopupMenu makePopupMenu(FlexoObject focusedObject, MenuFilter filter) {
		if (focusedObject != null) {
			_popupMenu = buildContextualMenu(focusedObject, filter, currentSelection()).makePopupMenu(focusedObject);
		}
		else {
			_popupMenu = new JPopupMenu();
		}
		return _popupMenu;
	}

	/**
	 * Appends the actions of <code>focusedObject</code> to a menu built elsewhere (the menu of a text editor for instance), in their groups
	 * and submenus, after a separator when the menu is not empty. The global selection is the one of the selection manager.
	 *
	 * @return true when at least one action was added
	 */
	public boolean addActionsTo(JPopupMenu menu, FlexoObject focusedObject, MenuFilter filter) {
		if (focusedObject == null || getEditor() == null) {
			return false;
		}
		ContextualMenu contextualMenu = buildContextualMenu(focusedObject, filter != null ? filter : ALL, currentSelection());
		if (contextualMenu.isEmpty()) {
			return false;
		}
		if (menu.getComponentCount() > 0) {
			menu.addSeparator();
		}
		contextualMenu.fill(menu, focusedObject);
		return true;
	}

	/**
	 * A submenu holding the actions of <code>focusedObject</code>, in their groups and submenus, or null when it has none. The actions
	 * apply to <code>focusedObject</code> alone (it is their global selection), whatever the current selection: a submenu for the
	 * container of the selected object must not act on that object
	 */
	public JMenu makeSubMenu(String text, FlexoObject focusedObject, MenuFilter filter) {
		if (focusedObject == null || getEditor() == null) {
			return null;
		}
		Vector<FlexoObject> globalSelection = new Vector<>();
		globalSelection.add(focusedObject);
		ContextualMenu contextualMenu = buildContextualMenu(focusedObject, filter != null ? filter : ALL, globalSelection);
		if (contextualMenu.isEmpty()) {
			return null;
		}
		JMenu returned = new JMenu(text);
		contextualMenu.fill(returned, focusedObject);
		return returned;
	}

	private Vector<FlexoObject> currentSelection() {
		return _selectionManager != null ? _selectionManager.getSelection() : null;
	}

	private ContextualMenu buildContextualMenu(FlexoObject focusedObject, MenuFilter filter, Vector<FlexoObject> globalSelection) {
		ContextualMenu contextualMenu = new ContextualMenu(globalSelection);
		for (@SuppressWarnings("rawtypes")
		FlexoActionFactory next : focusedObject.getActionList()) {
			if (filter.acceptActionType(next) && getEditor().isActionVisible(next, focusedObject,
					globalSelection)) {
				contextualMenu.putAction(next);
			}
		}
		if (focusedObject instanceof FlexoConceptInstance) {
			FlexoConceptInstance fci = (FlexoConceptInstance) focusedObject;
			FlexoConcept commonConcept = fci.getFlexoConcept();
			if (FlexoAction.isHomogeneousFlexoConceptInstanceSelection(focusedObject, globalSelection)) {
				if (commonConcept.hasSynchronizationScheme() && fci instanceof VirtualModelInstance) {
					contextualMenu.putAction(new SynchronizationSchemeActionFactory(commonConcept.getSynchronizationScheme(),
							(VirtualModelInstance<?, ?>) fci));
				}
				if (commonConcept.hasActionScheme()) {
					for (ActionScheme as : commonConcept.getAccessibleActionSchemes()) {
						if (as.getVisibility() == Visibility.Public) {
							ActionSchemeActionFactory factory = new ActionSchemeActionFactory(as, fci);
							// The visibility of a behaviour (@Visible) is not the one of an action of the object action list
							if (getEditor().isActionVisible((FlexoActionFactory) factory, fci, globalSelection)) {
								contextualMenu.putAction(factory);
							}
						}
					}
				}
				if (commonConcept.hasNavigationScheme()) {
					for (NavigationScheme ns : commonConcept.getNavigationSchemes()) {
						if (ns.getVisibility() == Visibility.Public) {
							NavigationSchemeActionFactory factory = new NavigationSchemeActionFactory(ns, fci);
							if (getEditor().isActionVisible((FlexoActionFactory) factory, fci, globalSelection)) {
								contextualMenu.putAction(factory);
							}
						}
					}
				}
				if (commonConcept.hasDeletionScheme()) {
					for (DeletionScheme ds : commonConcept.getAccessibleDeletionSchemes()) {
						if (ds.getVisibility() == Visibility.Public) {
							contextualMenu.putAction(new DeletionSchemeActionFactory(ds, fci));
						}
					}
				}
				/*if (commonConcept instanceof VirtualModel) {
					for (FlexoConcept rootConcept : ((VirtualModel) commonConcept).getAllRootFlexoConcepts()) {
						AddFlexoConceptInstance<FMLRTVirtualModelInstance<VMI,?>>
					}
				}*/
			}
		}
		return contextualMenu;
	}

	public void showPopupMenuForObject(FlexoObject focusedObject, Component invoker, Point position) {
		_invoker = invoker;
		if (focusedObject != null) {
			makePopupMenu(focusedObject, ALL);
			// if (hasSelection())
			if (logger.isLoggable(Level.FINE)) {
				logger.fine("displayPopupMenu() for  " + focusedObject);
			}
			if (_popupMenu.getComponentCount() > 0) {
				_popupMenu.show(_invoker, position.x, position.y);
				_isPopupMenuDisplayed = true;
			}
			else {
				resetContextualMenuTriggering();
			}
		}
	}

	protected class ContextualMenu extends Hashtable<ActionGroup, ContextualMenuGroup> {
		final Hashtable<ActionMenu, ContextualSubMenu> _subMenus = new Hashtable<>();

		/** The global selection given to the actions of this menu */
		final Vector<FlexoObject> globalSelection;

		ContextualMenu(Vector<FlexoObject> globalSelection) {
			this.globalSelection = globalSelection;
		}

		public Vector<ContextualMenuGroup> orderedGroups() {
			Vector<ContextualMenuGroup> orderedGroups = new Vector<>(values());
			Collections.sort(orderedGroups, new Comparator<ContextualMenuGroup>() {
				@Override
				public int compare(ContextualMenuGroup o1, ContextualMenuGroup o2) {
					return o1.getActionGroup().getIndex() - o2.getActionGroup().getIndex();
				}
			});
			return orderedGroups;
		}

		public void putAction(FlexoActionFactory<?, ?, ?> actionType) {
			if (acceptAction(actionType)) {
				if (actionType.getActionMenu() != null) {
					ContextualSubMenu subMenu = ensureSubMenuCreated(actionType.getActionMenu());

					/*ContextualSubMenu subMenu = _subMenus.get(actionType.getActionMenu());
					if (subMenu == null) {
						subMenu = new ContextualSubMenu(actionType.getActionMenu());
						addSubMenu(subMenu);
						_subMenus.put(actionType.getActionMenu(), subMenu);
					}*/
					subMenu.addAction(actionType);
				}
				else {
					addAction(actionType);
				}
			}
		}

		private ContextualSubMenu ensureSubMenuCreated(ActionMenu actionMenu) {
			if (actionMenu.getParentMenu() != null) {
				ContextualSubMenu parentMenu = ensureSubMenuCreated(actionMenu.getParentMenu());
				ContextualSubMenu subMenu = parentMenu._subMenus.get(actionMenu);
				if (subMenu == null) {
					subMenu = new ContextualSubMenu(parentMenu, actionMenu);
					parentMenu.addSubMenu(subMenu);
					parentMenu._subMenus.put(actionMenu, subMenu);
				}
				return subMenu;
			}
			else {
				ContextualSubMenu subMenu = _subMenus.get(actionMenu);
				if (subMenu == null) {
					subMenu = new ContextualSubMenu(this, actionMenu);
					addSubMenu(subMenu);
					_subMenus.put(actionMenu, subMenu);
				}
				return subMenu;
			}
		}

		public void addAction(FlexoActionFactory<?, ?, ?> actionType) {
			if (acceptAction(actionType)) {
				ContextualMenuGroup contextualMenuGroup = get(actionType.getActionGroup());
				if (contextualMenuGroup == null) {
					contextualMenuGroup = new ContextualMenuGroup(actionType.getActionGroup());
					put(actionType.getActionGroup(), contextualMenuGroup);
				}
				contextualMenuGroup.addAction(actionType);
			}
		}

		public void addSubMenu(ContextualSubMenu subMenu) {
			ContextualMenuGroup contextualMenuGroup = get(subMenu.getActionMenu().getActionGroup());
			if (contextualMenuGroup == null) {
				contextualMenuGroup = new ContextualMenuGroup(subMenu.getActionMenu().getActionGroup());
				put(subMenu.getActionMenu().getActionGroup(), contextualMenuGroup);
			}
			contextualMenuGroup.addSubMenu(subMenu);
		}

		public JPopupMenu makePopupMenu(FlexoObject focusedObject) {
			JPopupMenu returned = new JPopupMenu();
			fill(returned, focusedObject);
			return returned;
		}

		/** Appends the groups of this menu to <code>menu</code>, separated */
		void fill(JPopupMenu menu, FlexoObject focusedObject) {
			boolean addSeparator = false;
			for (ContextualMenuGroup menuGroup : orderedGroups()) {
				if (addSeparator) {
					menu.addSeparator();
				}
				addSeparator = true;
				for (ContextualSubMenu contextualSubMenu : menuGroup.orderedSubMenus()) {
					menu.add(contextualSubMenu.makeMenu(focusedObject));
				}
				for (FlexoActionFactory<?, ?, ?> flexoActionFactory : menuGroup.orderedActions()) {
					makeMenuItem(flexoActionFactory, focusedObject, globalSelection, menu);
				}
			}
		}

		/** Appends the groups of this menu to <code>menu</code>, separated */
		void fill(JMenu menu, FlexoObject focusedObject) {
			boolean addSeparator = false;
			for (ContextualMenuGroup menuGroup : orderedGroups()) {
				if (addSeparator) {
					menu.addSeparator();
				}
				addSeparator = true;
				for (ContextualSubMenu contextualSubMenu : menuGroup.orderedSubMenus()) {
					menu.add(contextualSubMenu.makeMenu(focusedObject));
				}
				for (FlexoActionFactory<?, ?, ?> flexoActionFactory : menuGroup.orderedActions()) {
					makeMenuItem(flexoActionFactory, focusedObject, globalSelection, menu);
				}
			}
		}

	}

	protected class ContextualMenuGroup {
		private final ActionGroup _actionGroup;
		private List<FlexoActionFactory<?, ?, ?>> actions;
		private List<ContextualSubMenu> subMenus;

		public ContextualMenuGroup(ActionGroup actionGroup) {
			_actionGroup = actionGroup;
			actions = new ArrayList<>();
			subMenus = new ArrayList<>();
		}

		public void addAction(FlexoActionFactory<?, ?, ?> actionType) {
			// should have already been checked, but it's more secure.
			if (acceptAction(actionType)) {
				actions.add(actionType);
			}
		}

		public void addSubMenu(ContextualSubMenu subMenu) {
			subMenus.add(subMenu);
		}

		public ActionGroup getActionGroup() {
			return _actionGroup;
		}

		public List<ContextualSubMenu> orderedSubMenus() {
			Collections.sort(subMenus, new Comparator<ContextualSubMenu>() {
				@Override
				public int compare(ContextualSubMenu o1, ContextualSubMenu o2) {
					return o1.getActionMenu().getIndex() - o2.getActionMenu().getIndex();
				}
			});
			return subMenus;
		}

		public List<FlexoActionFactory<?, ?, ?>> orderedActions() {
			// Let initial order
			/*Collections.sort(actions, new Comparator<FlexoActionFactory<?, ?, ?>>() {
				@Override
				public int compare(FlexoActionFactory<?, ?, ?> o1, FlexoActionFactory<?, ?, ?> o2) {
					return o1.getLocalizedName(getEditor().getServiceManager())
							.compareTo(o2.getLocalizedName(getEditor().getServiceManager()));
				}
			});*/
			return actions;
		}

	}

	protected class ContextualSubMenu extends ContextualMenu {
		private final ActionMenu _actionMenu;
		private final ContextualMenu parentMenu;

		public ContextualSubMenu(ContextualMenu parentMenu, ActionMenu actionMenu) {
			super(parentMenu.globalSelection);
			_actionMenu = actionMenu;
			this.parentMenu = parentMenu;
		}

		public ContextualMenu getParentMenu() {
			return parentMenu;
		}

		public ActionMenu getActionMenu() {
			return _actionMenu;
		}

		public JMenu makeMenu(FlexoObject focusedObject) {
			JMenu returned = new JMenu();
			returned.setText(getActionMenu().getLocalizedName(controller.getModuleLocales()));
			if (getActionMenu().getSmallIcon() != null) {
				returned.setIcon(getActionMenu().getSmallIcon());
			}
			fill(returned, focusedObject);
			return returned;
		}

	}

	public interface MenuFilter {
		public boolean acceptActionType(FlexoActionFactory<?, ?, ?> actionType);
	}

	private <A extends FlexoAction<A, T1, T2>, T1 extends FlexoObject, T2 extends FlexoObject> JMenuItem makeMenuItem(
			FlexoActionFactory<A, T1, T2> actionType, FlexoObject focusedObject, Vector<FlexoObject> selection, JPopupMenu menu) {
		MenuItemAction<A, T1, T2> action = makeMenuItemAction(actionType, focusedObject, selection);
		return action != null ? configureMenuItem(menu.add(action), action, actionType) : null;
	}

	<A extends FlexoAction<A, T1, T2>, T1 extends FlexoObject, T2 extends FlexoObject> JMenuItem makeMenuItem(
			FlexoActionFactory<A, T1, T2> actionType, FlexoObject focusedObject, Vector<FlexoObject> selection, JMenu menu) {
		MenuItemAction<A, T1, T2> action = makeMenuItemAction(actionType, focusedObject, selection);
		return action != null ? configureMenuItem(menu.add(action), action, actionType) : null;
	}

	/**
	 * The action of a menu item: <code>actionType</code> on <code>focusedObject</code>, with a copy of <code>selection</code> as global
	 * selection (the objects of a wrong type are discarded)
	 */
	@SuppressWarnings("unchecked")
	private <A extends FlexoAction<A, T1, T2>, T1 extends FlexoObject, T2 extends FlexoObject> MenuItemAction<A, T1, T2> makeMenuItemAction(
			FlexoActionFactory<A, T1, T2> actionType, FlexoObject focusedObject, Vector<FlexoObject> selection) {
		try {
			Vector<T2> globalSelection = new Vector<>();
			if (selection != null) {
				for (FlexoObject o : selection) {
					try {
						globalSelection.add((T2) o);
					} catch (ClassCastException e) {
						// This is not good type, discard this object
						logger.warning("Discard from selection " + o);
					}
				}
			}
			return new MenuItemAction<>(actionType, (T1) focusedObject, globalSelection, getEditor());
		} catch (ClassCastException exception) {
			logger.warning(
					"ClassCastException raised while trying to build FlexoAction " + actionType + " Exception: " + exception.getMessage());
			return null;
		}
	}

	private <A extends FlexoAction<A, T1, T2>, T1 extends FlexoObject, T2 extends FlexoObject> JMenuItem configureMenuItem(JMenuItem item,
			MenuItemAction<A, T1, T2> action, FlexoActionFactory<A, T1, T2> actionType) {
		item.setText(action.getLocalizedActionName());
		if (getEditor().getKeyStrokeFor(actionType) != null) {
			item.setAccelerator(getEditor().getKeyStrokeFor(actionType));
		}
		if (getEditor().getEnabledIconFor(actionType) != null) {
			item.setIcon(getEditor().getEnabledIconFor(actionType));
		}
		if (getEditor().getDisabledIconFor(actionType) != null) {
			item.setDisabledIcon(getEditor().getDisabledIconFor(actionType));
		}
		return item;
	}

	private JPopupMenu _popupMenu;

	public boolean isPopupMenuDisplayed() {
		return _isPopupMenuDisplayed;
	}

}
