package com.doumdoum.edt.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.ItemDecelExamBinding
import com.doumdoum.edt.network.DecelApi

class DecelExamAdapter(
    private val onAdd: (DecelApi.DecelExam) -> Unit
) : RecyclerView.Adapter<DecelExamAdapter.Holder>() {

    private val items = mutableListOf<DecelApi.DecelExam>()

    fun submit(exams: List<DecelApi.DecelExam>) {
        items.clear()
        items.addAll(exams)
        notifyDataSetChanged()
    }

    class Holder(val binding: ItemDecelExamBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemDecelExamBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val exam = items[position]
        holder.binding.examTitle.text = exam.title
        holder.binding.examSubject.text = exam.subjectName
        holder.binding.examMeta.text = holder.binding.root.context.getString(
            R.string.decel_meta, exam.durationMinutes, exam.questionCount
        )
        holder.binding.buttonAdd.setOnClickListener { onAdd(exam) }
    }
}
