package com.example.cryptonews.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.cryptonews.R
import com.example.cryptonews.data.api.models.NewsArticle
import com.example.cryptonews.databinding.ItemNewsBinding
import com.example.cryptonews.ui.models.TranslatedArticle
import java.text.SimpleDateFormat
import java.util.Locale

class NewsAdapter(
    private val onItemClick: (NewsArticle) -> Unit,
    private val onFavoriteClick: (NewsArticle) -> Unit,
    private val onBind: (NewsArticle) -> Unit = {}
) : RecyclerView.Adapter<NewsAdapter.NewsViewHolder>() {

    private var articles: List<NewsArticle> = emptyList()
    private var favoriteUrls: Set<String> = emptySet()
    private var translations: Map<String, TranslatedArticle> = emptyMap()

    fun updateList(newArticles: List<NewsArticle>) {
        articles = newArticles
        notifyDataSetChanged()
    }

    fun updateFavorites(favorites: Set<String>) {
        favoriteUrls = favorites
        notifyDataSetChanged()
    }

    fun updateTranslations(updated: Map<String, TranslatedArticle>) {
        translations = updated
        notifyDataSetChanged()
    }

    inner class NewsViewHolder(val binding: ItemNewsBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(article: NewsArticle) {
            binding.apply {
                val url = article.url ?: ""
                val translated = translations[url]
                newsTitle.text = translated?.title ?: article.title ?: "No title"
                newsSource.text = article.sourceName ?: "Unknown Source"

                // Format date
                article.publishedAt?.let { dateString ->
                    try {
                        val inputFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                        val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                        val date = inputFormat.parse(dateString)
                        newsDate.text = date?.let { outputFormat.format(it) } ?: dateString
                    } catch (e: Exception) {
                        try {
                            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
                            val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                            val date = inputFormat.parse(dateString)
                            newsDate.text = date?.let { outputFormat.format(it) } ?: dateString
                        } catch (e2: Exception) {
                            newsDate.text = dateString
                        }
                    }
                }

                // Load image with Glide
                article.imageUrl?.let { imageUrl ->
                    if (imageUrl.isNotBlank()) {
                        Glide.with(root.context)
                            .load(imageUrl)
                            .placeholder(R.drawable.ic_news_placeholder)
                            .error(R.drawable.ic_news_placeholder)
                            .centerCrop()
                            .into(newsImage)
                    } else {
                        newsImage.setImageResource(R.drawable.ic_news_placeholder)
                    }
                } ?: run {
                    newsImage.setImageResource(R.drawable.ic_news_placeholder)
                }

                // Set favorite icon
                favoriteIcon.setImageResource(
                    if (favoriteUrls.contains(url)) {
                        R.drawable.ic_favorite_filled
                    } else {
                        R.drawable.ic_favorite_border
                    }
                )

                // Set click listeners
                root.setOnClickListener { onItemClick(article) }
                favoriteIcon.setOnClickListener { onFavoriteClick(article) }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NewsViewHolder {
        val binding = ItemNewsBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return NewsViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NewsViewHolder, position: Int) {
        val article = articles[position]
        onBind(article)
        holder.bind(article)
    }

    override fun getItemCount(): Int = articles.size
}
