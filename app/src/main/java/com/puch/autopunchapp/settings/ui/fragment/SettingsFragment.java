package com.puch.autopunchapp.settings.ui.fragment;

import com.puch.autopunchapp.R;
import com.puch.autopunchapp.feature.bilibili.ui.activity.BilibiliSettingsActivity;
import com.puch.autopunchapp.feature.checkin.ui.activity.CheckInSettingsActivity;
import com.puch.autopunchapp.settings.ui.activity.FunctionSettingsActivity;
import com.puch.autopunchapp.feature.tieba.ui.activity.TiebaSettingsActivity;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class SettingsFragment extends Fragment {

    private LinearLayout cardFunctionSettings;
    private LinearLayout cardCheckInSettings;
    private LinearLayout cardTiebaSettings;
    private LinearLayout cardBilibiliSettings;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        cardFunctionSettings = view.findViewById(R.id.card_function_settings);
        cardCheckInSettings = view.findViewById(R.id.card_check_in_settings);
        cardTiebaSettings = view.findViewById(R.id.card_tieba_settings);
        cardBilibiliSettings = view.findViewById(R.id.card_bilibili_settings);

        cardFunctionSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), FunctionSettingsActivity.class);
            startActivity(intent);
        });

        cardCheckInSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), CheckInSettingsActivity.class);
            startActivity(intent);
        });

        cardTiebaSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), TiebaSettingsActivity.class);
            startActivity(intent);
        });

        cardBilibiliSettings.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), BilibiliSettingsActivity.class);
            startActivity(intent);
        });
    }
}
