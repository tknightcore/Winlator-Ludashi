package com.winlator.cmod.widget;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.winlator.cmod.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CPUListView extends LinearLayout {
    private List<String> checkedCPUList;
    private final int numProcessors;

    public CPUListView(Context context) {
        this(context, null);
    }

    public CPUListView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CPUListView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setOrientation(HORIZONTAL);
        numProcessors = Math.max(1, Runtime.getRuntime().availableProcessors());
        refreshContent();
    }

    private void refreshContent() {
        removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(getContext());

        for (int i = 0; i < numProcessors; i++) {
            View itemView = inflater.inflate(R.layout.cpu_list_item, this, false);
            String tag = "CPU"+i;
            CheckBox checkBox = itemView.findViewById(R.id.CheckBox);
            checkBox.setTag(tag);
            checkBox.setChecked(checkedCPUList == null || checkedCPUList.contains(String.valueOf(i)));

            ((TextView)itemView.findViewById(R.id.TextView)).setText(tag);
            addView(itemView);
        }
    }

    public void setCheckedCPUList(String checkedCPUList) {
        ArrayList<String> normalized = new ArrayList<>();
        if (checkedCPUList != null && !checkedCPUList.trim().isEmpty()) {
            for (String value : checkedCPUList.split(",")) {
                String cpuId = value.trim();
                if (!cpuId.isEmpty() && cpuId.matches("[0-9]+") && !normalized.contains(cpuId)) {
                    normalized.add(cpuId);
                }
            }
        }
        this.checkedCPUList = normalized;
        refreshContent();
    }

    public void setCheckedCPUList(int from, int to) {
        checkedCPUList = new ArrayList<>();
        int start = Math.max(0, from);
        int end = Math.min(numProcessors, to);
        for (int i = start; i < end; i++) checkedCPUList.add(String.valueOf(i));
        refreshContent();
    }

    public String getCheckedCPUListAsString() {
        StringBuilder cpuList = new StringBuilder();

        for (int i = 0; i < numProcessors; i++) {
            CheckBox checkBox = findViewWithTag("CPU" + i);
            if (checkBox != null && checkBox.isChecked()) {
                if (cpuList.length() > 0) cpuList.append(',');
                cpuList.append(i);
            }
        }
        return cpuList.toString();
    }

    public boolean[] getCheckedCPUList() {
        boolean[] cpuList = new boolean[numProcessors];
        for (int i = 0; i < numProcessors; i++) {
            CheckBox checkBox = findViewWithTag("CPU"+i);
            cpuList[i] = checkBox.isChecked();
        }
        return cpuList;
    }

    public int getNumProcessors() {
        return numProcessors;
    }

    public void setCheckboxesEnabled(boolean enabled) {
        for (int i = 0; i < numProcessors; i++) {
            CheckBox checkBox = findViewWithTag("CPU" + i);
            if (checkBox != null) checkBox.setEnabled(enabled);
        }
    }
}
