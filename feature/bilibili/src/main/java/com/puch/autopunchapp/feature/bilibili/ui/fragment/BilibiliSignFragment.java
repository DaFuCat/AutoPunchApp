package com.puch.autopunchapp.feature.bilibili.ui.fragment;

import com.puch.autopunchapp.feature.bilibili.R;
import com.puch.autopunchapp.core.base.BaseLogFragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public class BilibiliSignFragment extends BaseLogFragment {

    private Button btnSign;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_bilibili, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initViews(view);
    }

    private void initViews(View view) {
        btnSign = view.findViewById(R.id.btn_sign);
        btnSign.setOnClickListener(v -> performSign());

        initLogViews(view, R.id.sv_logs, R.id.tv_logs);
    }

    private void performSign() {
        // TODO: 实现B站签到逻辑
    }
}
