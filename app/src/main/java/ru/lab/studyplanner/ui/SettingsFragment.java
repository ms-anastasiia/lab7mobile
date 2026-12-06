package ru.lab.studyplanner.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.databinding.FragmentSettingsBinding;

public class SettingsFragment extends Fragment {
    private FragmentSettingsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        binding.lightTheme.setOnClickListener(v -> ThemeMode.choose(requireContext(), false));
        binding.darkTheme.setOnClickListener(v -> ThemeMode.choose(requireContext(), true));
        showChoice();
        return binding.getRoot();
    }

    private void showChoice() {
        boolean dark = ThemeMode.darkActive(requireContext());
        binding.lightMark.setVisibility(dark ? View.GONE : View.VISIBLE);
        binding.darkMark.setVisibility(dark ? View.VISIBLE : View.GONE);
        binding.lightTheme.setBackgroundResource(dark ? R.drawable.bg_card_pink : R.drawable.bg_field);
        binding.darkTheme.setBackgroundResource(dark ? R.drawable.bg_field : R.drawable.bg_card_lilac);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
