package com.arkay.gkinhindi.adapter_reader;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.arkay.gkinhindi.Constants;
import com.arkay.gkinhindi.PreferenceUtils;
import com.arkay.gkinhindi.R;
import com.arkay.gkinhindi.clickListener.LanguageClickListener;
import com.arkay.gkinhindi.model_reader.LanguageModel;

import java.util.ArrayList;

public class LanguageListAdapter extends RecyclerView.Adapter<LanguageListAdapter.ViewHolder> {

    private final LanguageClickListener listener_LanguageList;
    private final Context mContext_LanguageList;
    private int selectedItem_LanguageList;
    private final ArrayList<LanguageModel> languages_LanguageList;

    public LanguageListAdapter(Context mContext, LanguageClickListener mListener) {
        this.mContext_LanguageList = mContext;
        this.languages_LanguageList = Constants.createArrayLanguage();
        PreferenceUtils prefUtils = PreferenceUtils.getInstance(mContext);
        this.selectedItem_LanguageList = Constants.resolveValidLanguageIndex(
                this.languages_LanguageList,
                prefUtils.getInt(Constants.PREF_LANGUAGE_NUMBER, 0),
                prefUtils.getString(Constants.PREF_LANGUAGE_KEY, ""));
        this.listener_LanguageList = mListener;
    }

    @Override
    public int getItemCount() {
        if (languages_LanguageList == null) {
            return 0;
        } else {
            return languages_LanguageList.size();
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_language_act, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(position);
    }

    public void setSelectedItem_LanguageList(int position) {
        if (position >= 0 && position < getItemCount() && selectedItem_LanguageList != position) {
            int prev = selectedItem_LanguageList;
            selectedItem_LanguageList = position;
            notifyItemChanged(prev);
            notifyItemChanged(selectedItem_LanguageList);
        }
    }

    public class ViewHolder extends RecyclerView.ViewHolder implements View.OnClickListener {

        ImageView imgFlag_LanguageList;
        ImageView imgChoice_LanguageList;
        TextView tvLang_LanguageList;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgFlag_LanguageList = itemView.findViewById(R.id.img_flag);
            tvLang_LanguageList = itemView.findViewById(R.id.tv_name);
            imgChoice_LanguageList = itemView.findViewById(R.id.iv_selected_state);
            itemView.setOnClickListener(this);
        }

        @Override
        public void onClick(View v) {
            int position = getBindingAdapterPosition();
            if (position == RecyclerView.NO_POSITION) {
                position = getAdapterPosition();
            }

            if (position >= 0 && position < getItemCount() && position != selectedItem_LanguageList) {
                int previousSelected = selectedItem_LanguageList;
                selectedItem_LanguageList = position;
                notifyItemChanged(previousSelected);
                notifyItemChanged(selectedItem_LanguageList);

                if (listener_LanguageList != null) {
                    listener_LanguageList.onLangClickListener(position);
                }
            }
        }

        public void bind(int position) {
            if (languages_LanguageList == null || position < 0 || position >= languages_LanguageList.size()) {
                return;
            }
            LanguageModel language = languages_LanguageList.get(position);

            tvLang_LanguageList.setText(language.getNameLanguage_LanModel());
            imgFlag_LanguageList.setImageResource(language.getImgResource_LanModel());

            boolean isSelected = (selectedItem_LanguageList == position);
            if (isSelected) {
                itemView.setBackgroundResource(R.drawable.bg_item_language_selected);
                tvLang_LanguageList.setTextColor(ContextCompat.getColor(mContext_LanguageList, R.color.colorAccent));
                imgChoice_LanguageList.setImageResource(R.drawable.ic_choice);
            } else {
                itemView.setBackgroundResource(R.drawable.bg_item_language_normal);
                tvLang_LanguageList.setTextColor(ContextCompat.getColor(mContext_LanguageList, R.color.colorTextPrimary));
                imgChoice_LanguageList.setImageResource(R.drawable.ic_no_choice);
            }
        }
    }
}