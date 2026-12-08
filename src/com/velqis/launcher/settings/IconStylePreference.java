package com.velqis.launcher.settings;

import android.content.Context;
import android.util.AttributeSet;

import androidx.preference.Preference;

import com.velqis.launcher.R;
import com.velqis.launcher.graphics.IconShapeOverride;
import com.velqis.launcher.views.IconStyleDialog;

/**
 * Settings row that opens the same "Icon style" sheet as the home screen long-press menu.
 * A plain {@link Preference} is used because the settings theme cannot inflate the AppCompat list
 * dialog a {@code ListPreference} would need.
 */
public class IconStylePreference extends Preference {

    public IconStylePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setPersistent(false);
        setTitle(R.string.icon_style_title);
        refreshSummary();
    }

    @Override
    protected void onClick() {
        IconStyleDialog.show(getContext());
    }

    @Override
    public void onAttached() {
        super.onAttached();
        refreshSummary();
    }

    private void refreshSummary() {
        setSummary(IconStyleDialog.shapeLabel(getContext(),
                IconShapeOverride.getShapeKey(getContext())));
    }
}
