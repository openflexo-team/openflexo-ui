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


package org.openflexo.action;

import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import org.openflexo.foundation.FlexoObject;
import org.openflexo.foundation.fml.FMLPrettyPrintDelegate;
import org.openflexo.foundation.fml.FMLPrettyPrintable;
import org.openflexo.p2pp.RawSource.RawSourcePosition;

/**
 * The FML text of copied objects, for the system clipboard (UI-F-6): copying FML objects in a browser also gives their text, so that pasting
 * it in a text editor (the FML editor) gives FML, which its parsing turns into objects.
 *
 * @author sylvain
 */
public class FMLTextTransfer {

	private static final Logger logger = Logger.getLogger(FMLTextTransfer.class.getPackage().getName());

	private FMLTextTransfer() {
	}

	/**
	 * The FML text of the objects that are FML, separated by a blank line; an object inside another one of the list is left out (its text is
	 * in the one of its container). Null when none of them has an FML text
	 */
	public static String fmlTextOf(List<? extends FlexoObject> objects) {
		List<FMLPrettyPrintable> fmlObjects = new ArrayList<>();
		for (FlexoObject object : objects) {
			if (object instanceof FMLPrettyPrintable && !fmlObjects.contains(object)) {
				fmlObjects.add((FMLPrettyPrintable) object);
			}
		}
		StringBuilder returned = new StringBuilder();
		for (FMLPrettyPrintable object : fmlObjects) {
			if (isInsideAnother(object, fmlObjects)) {
				continue;
			}
			String text = object.getFMLPrettyPrint();
			if (text == null || text.isEmpty()) {
				continue;
			}
			if (returned.length() > 0) {
				returned.append("\n\n");
			}
			returned.append(text);
		}
		return returned.length() > 0 ? returned.toString() : null;
	}

	/** True when the text of <code>object</code> is inside the text of another object of <code>objects</code> */
	private static boolean isInsideAnother(FMLPrettyPrintable object, List<FMLPrettyPrintable> objects) {
		FMLPrettyPrintDelegate<?> delegate = object.getPrettyPrintDelegate();
		if (delegate == null || delegate.getStartLocation() == null || delegate.getEndLocation() == null) {
			return false;
		}
		for (FMLPrettyPrintable other : objects) {
			if (other == object || other.getDeclaringCompilationUnit() != object.getDeclaringCompilationUnit()) {
				continue;
			}
			FMLPrettyPrintDelegate<?> otherDelegate = other.getPrettyPrintDelegate();
			if (otherDelegate == null || otherDelegate.getStartLocation() == null || otherDelegate.getEndLocation() == null) {
				continue;
			}
			RawSourcePosition start = delegate.getStartLocation();
			RawSourcePosition end = delegate.getEndLocation();
			if (otherDelegate.getStartLocation().compareTo(start) <= 0 && end.compareTo(otherDelegate.getEndLocation()) <= 0
					&& !(otherDelegate.getStartLocation().compareTo(start) == 0 && otherDelegate.getEndLocation().compareTo(end) == 0)) {
				return true;
			}
		}
		return false;
	}

	/** Puts the FML text of <code>objects</code> on the system clipboard, when they have one; does nothing without a display */
	public static void putOnSystemClipboard(List<? extends FlexoObject> objects) {
		if (GraphicsEnvironment.isHeadless()) {
			return;
		}
		String text = fmlTextOf(objects);
		if (text == null) {
			return;
		}
		try {
			StringSelection selection = new StringSelection(text);
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, selection);
		} catch (IllegalStateException e) {
			// The clipboard is used by another application: the objects are still copied for the application
			logger.warning("Cannot put the FML text on the system clipboard: " + e.getMessage());
		}
	}
}
