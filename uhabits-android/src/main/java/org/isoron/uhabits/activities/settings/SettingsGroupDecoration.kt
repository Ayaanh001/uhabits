package org.isoron.uhabits.activities.settings

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Rect
import android.view.View
import android.view.ViewOutlineProvider
import androidx.preference.PreferenceCategory
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
import org.isoron.uhabits.R
import org.isoron.uhabits.utils.StyledResources
import java.lang.reflect.Method

class SettingsGroupDecoration(
    private val margin: Int,
    private val radiusLarge: Float,
    private val radiusSmall: Float,
    private val itemGap: Int
) : RecyclerView.ItemDecoration() {

    private var getItemMethod: Method? = null

    override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return

        val adapter = parent.adapter ?: return
        val item = getItem(adapter, position)

        if (item is PreferenceCategory) {
            outRect.top = margin * 2
            outRect.bottom = margin
        } else {
            outRect.left = margin
            outRect.right = margin
            
            // Add gap between items
            val nextItem = getItem(adapter, position + 1)
            if (nextItem != null && nextItem !is PreferenceCategory) {
                outRect.bottom = itemGap
            } else {
                outRect.bottom = margin // Bottom of group
            }
        }
    }

    override fun onDraw(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val adapter = parent.adapter ?: return
        val sr = StyledResources(parent.context)
        val bgColor = sr.getColor(R.attr.cardBgColor)

        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            val position = parent.getChildAdapterPosition(child)
            if (position == RecyclerView.NO_POSITION) continue

            val item = getItem(adapter, position)
            if (item == null || item is PreferenceCategory) {
                child.outlineProvider = ViewOutlineProvider.BACKGROUND
                child.clipToOutline = false
                continue
            }

            val isFirst = isFirstInGroup(adapter, position)
            val isLast = isLastInGroup(adapter, position)

            val shapeModel = ShapeAppearanceModel.builder()
                .setTopLeftCorner(CornerFamily.ROUNDED, if (isFirst) radiusLarge else radiusSmall)
                .setTopRightCorner(CornerFamily.ROUNDED, if (isFirst) radiusLarge else radiusSmall)
                .setBottomLeftCorner(CornerFamily.ROUNDED, if (isLast) radiusLarge else radiusSmall)
                .setBottomRightCorner(CornerFamily.ROUNDED, if (isLast) radiusLarge else radiusSmall)
                .build()

            val drawable = MaterialShapeDrawable(shapeModel).apply {
                fillColor = ColorStateList.valueOf(bgColor)
            }
            
            drawable.setBounds(child.left, child.top, child.right, child.bottom)
            drawable.draw(c)

            // Clip the view itself so ripples stay within the rounded corners
            if (child.tag != shapeModel) {
                child.outlineProvider = object : ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: Outline) {
                        drawable.setBounds(0, 0, view.width, view.height)
                        drawable.getOutline(outline)
                    }
                }
                child.clipToOutline = true
                child.tag = shapeModel
            }
        }
    }

    private fun getItem(adapter: RecyclerView.Adapter<*>, position: Int): Any? {
        if (position < 0 || position >= adapter.itemCount) return null
        if (getItemMethod == null) {
            try {
                getItemMethod = adapter.javaClass.getMethod("getItem", Int::class.javaPrimitiveType).apply {
                    isAccessible = true
                }
            } catch (e: Exception) {
                return null
            }
        }
        return try {
            getItemMethod?.invoke(adapter, position)
        } catch (e: Exception) {
            null
        }
    }

    private fun isFirstInGroup(adapter: RecyclerView.Adapter<*>, position: Int): Boolean {
        if (position == 0) return true
        val prevItem = getItem(adapter, position - 1)
        return prevItem is PreferenceCategory
    }

    private fun isLastInGroup(adapter: RecyclerView.Adapter<*>, position: Int): Boolean {
        if (position == adapter.itemCount - 1) return true
        val nextItem = getItem(adapter, position + 1)
        return nextItem is PreferenceCategory
    }
}
