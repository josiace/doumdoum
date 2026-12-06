package com.doumdoum.edt.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.doumdoum.edt.R
import com.doumdoum.edt.databinding.ItemExamBinding
import com.doumdoum.edt.network.DecelApi

class ExamsAdapter(
    private val onPlan: (DecelApi.Exam) -> Unit,
    private val onTake: (DecelApi.Exam) -> Unit,
    private val onRevise: (DecelApi.Exam) -> Unit
) : RecyclerView.Adapter<ExamsAdapter.Holder>() {

    private val items = mutableListOf<DecelApi.Exam>()

    fun submit(exams: List<DecelApi.Exam>) {
        items.clear()
        items.addAll(exams)
        notifyDataSetChanged()
    }

    class Holder(val binding: ItemExamBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemExamBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val exam = items[position]
        holder.binding.examTitle.text = exam.title
        holder.binding.examSubject.text = exam.subjectName
        holder.binding.examMeta.text = holder.binding.root.context.getString(
            R.string.decel_meta, exam.durationMinutes, exam.questionCount
        )
        holder.binding.buttonAdd.setOnClickListener { onPlan(exam) }
        holder.binding.buttonTake.setOnClickListener { onTake(exam) }
        holder.binding.buttonRevise.setOnClickListener { onRevise(exam) }
    }
}
