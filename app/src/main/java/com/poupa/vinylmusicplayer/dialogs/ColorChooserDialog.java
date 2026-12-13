package com.poupa.vinylmusicplayer.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.poupa.vinylmusicplayer.R;
import com.poupa.vinylmusicplayer.dialogs.base.Dialogs;
import com.poupa.vinylmusicplayer.theme.ColorUtil;

import java.util.Locale;

/**
 * Choice of the primary or accent colour (PB-048: in place of the colour chooser of the abandoned material-dialogs,
 * with the same palette and the same flow): the main colours, then the shades of the one tapped; "Custom" lets the
 * user type a colour as #RRGGBB. The activity that shows it implements {@link ColorCallback}.
 */
public class ColorChooserDialog extends DialogFragment {
    private static final String TAG = "[TRACKTWO_COLOR_CHOOSER]";
    private static final String ARG_TITLE = "title";
    private static final String ARG_ACCENT = "accent";
    private static final String ARG_CUSTOM = "custom";
    private static final String ARG_PRESELECT = "preselect";
    private static final String STATE_TOP = "top";
    private static final String STATE_COLOR = "color";
    private static final String STATE_CUSTOM = "custom";
    private static final String STATE_HEX = "hex";

    public interface ColorCallback {
        void onColorSelection(@NonNull ColorChooserDialog dialog, @ColorInt int selectedColor);

        void onColorChooserDismissed(@NonNull ColorChooserDialog dialog);
    }

    public static class Builder {
        private final Bundle args = new Bundle();

        public Builder(@NonNull final FragmentActivity activity, @StringRes final int title) {
            args.putInt(ARG_TITLE, title);
        }

        public Builder accentMode(final boolean accent) {
            args.putBoolean(ARG_ACCENT, accent);
            return this;
        }

        public Builder allowUserColorInput(final boolean allow) {
            args.putBoolean(ARG_CUSTOM, allow);
            return this;
        }

        /** Colours are always opaque: the bars and the texts on them would not be readable otherwise */
        public Builder allowUserColorInputAlpha(final boolean ignored) {
            return this;
        }

        public Builder preselect(@ColorInt final int color) {
            args.putInt(ARG_PRESELECT, color);
            return this;
        }

        public void show(@NonNull final FragmentActivity activity) {
            final ColorChooserDialog dialog = new ColorChooserDialog();
            dialog.setArguments(args);
            dialog.show(activity.getSupportFragmentManager(), TAG);
        }
    }

    /** Index of the main colour whose shades are shown, -1 for the main colours */
    private int top = -1;
    @ColorInt private int selected;
    private ColorAdapter adapter;
    private com.google.android.material.textfield.TextInputLayout hexLayout;
    @Nullable private Dialogs.TextInput hexInput;
    private boolean customMode;

    @StringRes
    public int getTitle() {
        return requireArguments().getInt(ARG_TITLE);
    }

    private boolean accent() {
        return requireArguments().getBoolean(ARG_ACCENT);
    }

    @NonNull
    private int[] colors() {
        if (top < 0) {return accent() ? ColorPalette.ACCENT_COLORS : ColorPalette.PRIMARY_COLORS;}
        return accent() ? ColorPalette.ACCENT_COLORS_SUB[top] : ColorPalette.PRIMARY_COLORS_SUB[top];
    }

    /** @return the main colour that has this colour among its shades, -1 if none (a custom colour) */
    private int topOf(@ColorInt final int color) {
        final int[][] subs = accent() ? ColorPalette.ACCENT_COLORS_SUB : ColorPalette.PRIMARY_COLORS_SUB;
        for (int i = 0; i < subs.length; i++) {
            for (final int shade : subs[i]) {
                if (shade == color) {return i;}
            }
        }
        return -1;
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable final Bundle savedInstanceState) {
        final Context context = requireContext();
        selected = (savedInstanceState != null) ? savedInstanceState.getInt(STATE_COLOR)
                : requireArguments().getInt(ARG_PRESELECT, accent() ? ColorPalette.ACCENT_COLORS[0] : ColorPalette.PRIMARY_COLORS[0]);
        top = (savedInstanceState != null) ? savedInstanceState.getInt(STATE_TOP) : topOf(selected);
        customMode = (savedInstanceState != null) && savedInstanceState.getBoolean(STATE_CUSTOM);

        final RecyclerView grid = new RecyclerView(context);
        grid.setLayoutManager(new GridLayoutManager(context, 4));
        adapter = new ColorAdapter();
        grid.setAdapter(adapter);

        final Dialogs.TextInput hex = Dialogs.textInput(context, getString(R.string.color_chooser_hex_hint),
                String.format(Locale.ROOT, "#%06X", 0xFFFFFF & selected), InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        hexInput = hex;
        hexLayout = hex.layout;
        hexLayout.setVisibility(View.GONE);
        hex.editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(final CharSequence s, final int start, final int count, final int after) {}

            @Override
            public void onTextChanged(final CharSequence s, final int start, final int before, final int count) {}

            @Override
            public void afterTextChanged(final Editable s) {
                final Integer parsed = parseHex(s.toString());
                hexLayout.setError((parsed == null) ? getString(R.string.color_chooser_hex_invalid) : null);
                if (parsed != null) {selected = parsed;}
            }
        });
        // After a rotation in custom mode: the text typed, even if not a colour yet (the field has no id, Android
        // would not keep it). Only then: the watcher takes a valid text as the colour chosen
        final String typed = customMode ? savedInstanceState.getString(STATE_HEX) : null;
        if (typed != null) {hex.editText.setText(typed);}

        final LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        final int margin = getResources().getDimensionPixelSize(R.dimen.md_dialog_frame_margin);
        content.setPadding(margin / 2, margin / 2, margin / 2, 0);
        content.addView(grid, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        content.addView(hexLayout);

        final AlertDialog dialog = Dialogs.builder(context)
                .setTitle(getTitle())
                .setView(content)
                .setPositiveButton(R.string.color_chooser_done, null) // its action is set when the dialog shows
                .setNegativeButton(android.R.string.cancel, null)
                .setNeutralButton(R.string.color_chooser_custom, null)
                .create();
        return Dialogs.accent(dialog, shown -> {
            // Done: an invalid custom colour is not taken and the dialog stays open on its error; it would otherwise
            // give back the last valid colour, which the field no longer shows
            Dialogs.keepOpen(dialog, DialogInterface.BUTTON_POSITIVE, () -> {
                if (!canAccept(customMode, hex.text())) {return;}
                if (getActivity() instanceof ColorCallback) {((ColorCallback) getActivity()).onColorSelection(this, selected);}
                dialog.dismiss();
            });
            // Neutral: "Back" from the shades to the main colours, "Custom" on the main colours; never closes
            Dialogs.keepOpen(dialog, DialogInterface.BUTTON_NEUTRAL, () -> {
                if (customMode) {
                    customMode = false;
                } else if (top >= 0) {
                    top = -1;
                } else if (requireArguments().getBoolean(ARG_CUSTOM)) {
                    customMode = true;
                    hex.editText.setText(String.format(Locale.ROOT, "#%06X", 0xFFFFFF & selected));
                }
                refresh(dialog, grid);
            });
            refresh(dialog, grid);
        });
    }

    private void refresh(@NonNull final AlertDialog dialog, @NonNull final RecyclerView grid) {
        grid.setVisibility(customMode ? View.GONE : View.VISIBLE);
        hexLayout.setVisibility(customMode ? View.VISIBLE : View.GONE);
        final Button neutral = dialog.getButton(DialogInterface.BUTTON_NEUTRAL);
        if (neutral != null) {
            final boolean canCustom = requireArguments().getBoolean(ARG_CUSTOM);
            neutral.setText((customMode || (top >= 0)) ? R.string.color_chooser_back : R.string.color_chooser_custom);
            neutral.setVisibility((customMode || (top >= 0) || canCustom) ? View.VISIBLE : View.GONE);
        }
        adapter.notifyDataSetChanged();
    }

    /** @return whether Done may give the colour chosen: in custom mode, only while the text typed is a colour */
    static boolean canAccept(final boolean customMode, @NonNull final String hexText) {
        return !customMode || (parseHex(hexText) != null);
    }

    /** @return the colour of "#RRGGBB" or "RRGGBB", opaque; null if it is not one */
    @Nullable
    static Integer parseHex(@NonNull final String text) {
        final String hex = text.trim().startsWith("#") ? text.trim().substring(1) : text.trim();
        if (!hex.matches("[0-9A-Fa-f]{6}")) {return null;}
        return 0xFF000000 | Integer.parseInt(hex, 16);
    }

    @Override
    public void onSaveInstanceState(@NonNull final Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TOP, top);
        outState.putInt(STATE_COLOR, selected);
        outState.putBoolean(STATE_CUSTOM, customMode);
        if (customMode && (hexInput != null)) {outState.putString(STATE_HEX, hexInput.text());}
    }

    @Override
    public void onDismiss(@NonNull final DialogInterface dialog) {
        super.onDismiss(dialog);
        if (getActivity() instanceof ColorCallback) {((ColorCallback) getActivity()).onColorChooserDismissed(this);}
    }

    private final class ColorAdapter extends RecyclerView.Adapter<ColorAdapter.Holder> {
        final class Holder extends RecyclerView.ViewHolder {
            Holder(@NonNull final View view) {
                super(view);
            }
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull final ViewGroup parent, final int viewType) {
            final View circle = new View(parent.getContext());
            final int size = (int) (56 * parent.getResources().getDisplayMetrics().density);
            final int margin = (int) (6 * parent.getResources().getDisplayMetrics().density);
            final RecyclerView.LayoutParams params = new RecyclerView.LayoutParams(size, size);
            params.setMargins(margin, margin, margin, margin);
            circle.setLayoutParams(params);
            return new Holder(circle);
        }

        @Override
        public void onBindViewHolder(@NonNull final Holder holder, final int position) {
            final int color = colors()[position];
            final boolean isSelected = (top >= 0) ? (color == selected) : (position == topOf(selected));
            final GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(color);
            if (isSelected) {
                // A ring readable on the colour marks the current choice
                circle.setStroke((int) (4 * holder.itemView.getResources().getDisplayMetrics().density),
                        ColorUtil.isColorLight(color) ? Color.BLACK : Color.WHITE);
            }
            holder.itemView.setBackground(circle);
            holder.itemView.setContentDescription(String.format(Locale.ROOT, "#%06X", 0xFFFFFF & color));
            holder.itemView.setOnClickListener(v -> {
                if (top < 0) {
                    top = holder.getBindingAdapterPosition();
                    final int[] shades = accent() ? ColorPalette.ACCENT_COLORS_SUB[top] : ColorPalette.PRIMARY_COLORS_SUB[top];
                    // The main colour itself is one of its shades (500, or A400 for accents)
                    selected = accent() ? shades[2] : shades[5];
                } else {
                    selected = color;
                }
                final Dialog dialog = getDialog();
                if (dialog instanceof AlertDialog) {refresh((AlertDialog) dialog, (RecyclerView) holder.itemView.getParent());}
            });
        }

        @Override
        public int getItemCount() {
            return colors().length;
        }
    }
}
