/**
 *
 * Copyright (c) 2026, Openflexo
 *
 * This file is part of Openflexo-technology-adapter-ui, a component of the software infrastructure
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
 *          of EPL 1.0, the licensors of this Program grant you additional
 *          permission to convey the resulting work. *
 *
 * This software is distributed in the hope that it will be useful, but WITHOUT ANY
 * WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR
 * PURPOSE.
 *
 * See http://www.openflexo.org/license.html for details.
 *
 *
 * Please contact Openflexo (openflexo-contacts@openflexo.org)
 * or visit www.openflexo.org if you need additional information.
 *
 */

package org.openflexo.fml.controller.widget.fmleditor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.openflexo.foundation.fml.FMLCompilationUnit;
import org.openflexo.foundation.fml.FMLObject;
import org.openflexo.foundation.fml.FlexoBehaviour;
import org.openflexo.foundation.fml.FlexoConcept;
import org.openflexo.foundation.fml.controlgraph.FMLControlGraph;

/**
 * What a position in the text of an {@link FMLEditor} designates (UI-F-6): the objects whose text holds it, from the compilation unit down
 * to the most precise one, as located by the last parsing.<br>
 * The locations are those of the last parsed text: when the text was edited since and does not parse, they are not valid and the context
 * holds no object.
 *
 * @author sylvain
 */
public class FMLTextContext {

	private final int offset;
	private final List<FMLObject> objects;
	private final boolean locationsValid;

	/**
	 * @param offset
	 *            the position in the text
	 * @param objects
	 *            the objects holding the position, outermost first
	 * @param locationsValid
	 *            true when the text is the one the objects were located in
	 */
	FMLTextContext(int offset, List<FMLObject> objects, boolean locationsValid) {
		this.offset = offset;
		this.objects = locationsValid ? Collections.unmodifiableList(new ArrayList<>(objects)) : Collections.emptyList();
		this.locationsValid = locationsValid;
	}

	/** The position in the text */
	public int getOffset() {
		return offset;
	}

	/** True when the objects were located in the text displayed: false when the text was edited since and does not parse */
	public boolean areLocationsValid() {
		return locationsValid;
	}

	/** The objects holding the position, from the outermost (the compilation unit) to the most precise (a statement, an expression) */
	public List<FMLObject> getObjects() {
		return objects;
	}

	/**
	 * The object the position designates: the most precise one holding it that is not a statement (in the body of a behaviour, the
	 * behaviour; on a property, the property; on a concept name, the concept), null when there is none. These are the objects shown by the
	 * browsers, the actions of a statement are not those of the menu of the text
	 */
	public FMLObject getDesignatedObject() {
		int index = designatedIndex();
		return index >= 0 ? objects.get(index) : null;
	}

	private int designatedIndex() {
		for (int i = objects.size() - 1; i >= 0; i--) {
			if (!(objects.get(i) instanceof FMLControlGraph)) {
				return i;
			}
		}
		return -1;
	}

	/**
	 * The structural objects around the designated one, the innermost first: behaviours, concepts (VirtualModels included) and the
	 * compilation unit. The objects in between (statements, expressions) are left out
	 */
	public List<FMLObject> getEnclosingObjects() {
		List<FMLObject> returned = new ArrayList<>();
		for (int i = designatedIndex() - 1; i >= 0; i--) {
			FMLObject object = objects.get(i);
			if (isStructural(object)) {
				returned.add(object);
			}
		}
		return returned;
	}

	private static boolean isStructural(FMLObject object) {
		return object instanceof FlexoBehaviour || object instanceof FlexoConcept || object instanceof FMLCompilationUnit;
	}

	@Override
	public String toString() {
		return "FMLTextContext[" + offset + (locationsValid ? "" : ", locations not valid") + ", " + objects + "]";
	}
}
