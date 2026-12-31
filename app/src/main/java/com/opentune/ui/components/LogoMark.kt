package com.opentune.ui.components

import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser

/** Compact turntable silhouette for single-colour surfaces. */
internal const val MARK_VIEWPORT = 108f

internal val MARK_PATH_DATA = "M40,31H68Q77,31 77,40V68Q77,77 68,77H40Q31,77 31,68V40Q31,31 40,31Z M51,36a17,17 0,1 0,0,34a17,17 0,1 0,0,-34 M51,46a7,7 0,1 1,0,14a7,7 0,1 1,0,-14 M71,38L69,54L61,64L58,61L65,52L67,38Z"

/** The mark as a [Path] in [MARK_VIEWPORT] units. */
internal fun markPath(): Path = PathParser().parsePathString(MARK_PATH_DATA).toPath()
