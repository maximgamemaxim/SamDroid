package com.maximgamemaxim.samdroid;

import android.os.Build;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.max2idea.android.qube.main.Config;
import com.max2idea.android.qube.main.QubeApplication;
import com.max2idea.android.qube.utils.EdgeToEdgeUtils;
import com.max2idea.android.qube.utils.ToolbarUtils;
import com.qube.emu.lib.R;

import java.io.File;

/** Shows the actual host/VM capabilities instead of claiming Samsung S7 support. */
public final class SamsungCompatibilityActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_samsung_compatibility);
        EdgeToEdgeUtils.apply(this, R.id.compatibility_root,
                R.id.compatibility_toolbar, R.id.compatibility_content);
        ToolbarUtils.setup(this, ToolbarUtils.config()
                .homeAsUp(true)
                .title(this, R.string.samdroid_compatibility)
                .onNavigationClick(() -> getOnBackPressedDispatcher().onBackPressed()));

        String abis = Build.SUPPORTED_ABIS == null || Build.SUPPORTED_ABIS.length == 0
                ? getString(R.string.version_unknown)
                : String.join(", ", Build.SUPPORTED_ABIS);
        boolean kvmNode = new File("/dev/kvm").exists();
        String kvm = getString(kvmNode
                ? R.string.samdroid_kvm_node_present
                : R.string.samdroid_kvm_node_missing);
        String guest = QubeApplication.arch == null
                ? getString(R.string.version_unknown)
                : QubeApplication.arch.name();

        TextView hostInfo = findViewById(R.id.compatibility_host_info);
        hostInfo.setText(getString(R.string.samdroid_host_info, abis, guest, kvm,
                Config.enableKVM ? getString(R.string.Yes) : getString(R.string.No)));
    }
}
