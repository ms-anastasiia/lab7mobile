package ru.lab.studyplanner.ui;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import ru.lab.studyplanner.R;
import ru.lab.studyplanner.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {
    private ActivityMainBinding binding;
    private int taskTimeFilter;
    private boolean keepTaskFilter;
    private final ActivityResultLauncher<String> notifications = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            granted -> {
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.bottomNav.setOnItemSelectedListener(item -> {
            openTab(item.getItemId());
            return true;
        });
        if (savedInstanceState == null) {
            binding.bottomNav.setSelectedItemId(R.id.nav_subjects);
            askNotifications();
        }
    }

    public int taskTimeFilter() {
        return taskTimeFilter;
    }

    public void showTasks(int timeFilter) {
        taskTimeFilter = timeFilter;
        keepTaskFilter = true;
        if (binding.bottomNav.getSelectedItemId() == R.id.nav_tasks) {
            openTab(R.id.nav_tasks);
        } else {
            binding.bottomNav.setSelectedItemId(R.id.nav_tasks);
        }
    }

    private void askNotifications() {
        if (Build.VERSION.SDK_INT < 33) {
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (getSharedPreferences("planner", MODE_PRIVATE).getBoolean("asked_notifications", false)) {
            return;
        }
        getSharedPreferences("planner", MODE_PRIVATE).edit().putBoolean("asked_notifications", true).apply();
        notifications.launch(Manifest.permission.POST_NOTIFICATIONS);
    }

    private void openTab(int itemId) {
        if (itemId == R.id.nav_tasks && keepTaskFilter) {
            keepTaskFilter = false;
        } else {
            taskTimeFilter = 0;
            keepTaskFilter = false;
        }
        Fragment fragment;
        if (itemId == R.id.nav_tasks) {
            fragment = new AssignmentsFragment();
        } else if (itemId == R.id.nav_assistant) {
            fragment = new AssistantFragment();
        } else if (itemId == R.id.nav_settings) {
            fragment = new SettingsFragment();
        } else {
            fragment = new SubjectsFragment();
        }
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.container, fragment)
                .commit();
    }
}
