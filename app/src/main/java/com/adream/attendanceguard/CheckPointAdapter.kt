package com.adream.attendanceguard

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial

class CheckPointAdapter(
    private val onToggle: (CheckPoint, Boolean) -> Unit,
    private val onTest: (CheckPoint) -> Unit,
    private val onEdit: (CheckPoint) -> Unit,
    private val onDelete: (CheckPoint) -> Unit,
) : RecyclerView.Adapter<CheckPointAdapter.ViewHolder>() {
    private val items = mutableListOf<CheckPoint>()

    fun submit(values: List<CheckPoint>) {
        items.clear()
        items.addAll(values)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_checkpoint, parent, false))
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.name.text = item.displayName
        holder.time.text = item.timeText
        val frequency = if (item.repeatMode == RepeatMode.WORKDAYS) "工作日（含节假日与调休）" else "每天"
        holder.detail.text = "$frequency · 检查之前 ${item.lookbackMinutes} 分钟内的全部考勤与签到"
        holder.enabled.setOnCheckedChangeListener(null)
        holder.enabled.isChecked = item.enabled
        holder.enabled.setOnCheckedChangeListener { _, checked -> onToggle(item, checked) }
        holder.test.setOnClickListener { onTest(item) }
        holder.edit.setOnClickListener { onEdit(item) }
        holder.delete.setOnClickListener { onDelete(item) }
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.itemName)
        val time: TextView = view.findViewById(R.id.itemTime)
        val detail: TextView = view.findViewById(R.id.itemDetail)
        val enabled: SwitchMaterial = view.findViewById(R.id.itemEnabled)
        val test: MaterialButton = view.findViewById(R.id.testCheckpoint)
        val edit: MaterialButton = view.findViewById(R.id.editCheckpoint)
        val delete: MaterialButton = view.findViewById(R.id.deleteCheckpoint)
    }
}
