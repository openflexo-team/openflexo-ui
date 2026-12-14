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

package org.openflexo.view.menu;

import java.awt.Component;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;

import javax.swing.Action;

/**
 * A component with its own edit commands, such as a text editor with its own undo history and its text clipboard (UI-F-6): while it has
 * the focus, the items of the Edit menu of the application run its commands instead of the actions of the application on the selection.
 * The focus decides what the commands apply to: text in a text editor, FML objects in a browser.
 *
 * @author sylvain
 */
public interface FocusedEditCommands {

	enum Command {
		UNDO, REDO, CUT, COPY, PASTE, SELECT_ALL
	}

	/**
	 * The action doing <code>command</code> in this component, null to leave the command to the application
	 */
	Action getEditCommand(Command command);

	/** The component with its own edit commands that holds the focus (or one of its descendants does), null when there is none */
	static FocusedEditCommands focused() {
		for (Component c = KeyboardFocusManager.getCurrentKeyboardFocusManager().getPermanentFocusOwner(); c != null; c = c.getParent()) {
			if (c instanceof FocusedEditCommands) {
				return (FocusedEditCommands) c;
			}
		}
		return null;
	}

	/** The action doing <code>command</code> in the component that holds the focus, null when it is left to the application */
	static Action focusedEditCommand(Command command) {
		FocusedEditCommands focused = focused();
		return focused != null ? focused.getEditCommand(command) : null;
	}

	/**
	 * Runs <code>command</code> in the component that holds the focus, when it has its own
	 *
	 * @return true when the component holding the focus took the command (even if it could not run it), false when it is left to the
	 *         application
	 */
	static boolean performFocusedEditCommand(Command command) {
		FocusedEditCommands focused = focused();
		Action action = focused != null ? focused.getEditCommand(command) : null;
		if (action == null) {
			return false;
		}
		if (action.isEnabled()) {
			action.actionPerformed(new ActionEvent(focused, ActionEvent.ACTION_PERFORMED, command.name()));
		}
		return true;
	}
}
