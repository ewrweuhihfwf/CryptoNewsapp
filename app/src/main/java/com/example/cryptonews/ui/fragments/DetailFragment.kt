package com.example.cryptonews.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.example.cryptonews.R
import com.example.cryptonews.data.api.models.NewsArticle
import com.example.cryptonews.databinding.FragmentDetailBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.fragment.app.activityViewModels
import com.example.cryptonews.ui.NewsViewModel


class DetailFragment : Fragment() {
    private var _binding: FragmentDetailBinding? = null
    private val binding get() = _binding!!

    private var article: NewsArticle? = null
    private val viewModel: NewsViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        arguments?.let {
            article = DetailFragmentArgs.fromBundle(it).article
            article?.let {
                setupUI()
                setupClickListeners()
                observeFavoriteStatus()
                observeTranslations()
            }
        }
    }

    private fun setupUI() {
        val currentArticle = article ?: return
        binding.apply {
            newsTitle.text = currentArticle.title ?: "No title"
            newsSource.text = currentArticle.sourceName ?: "Unknown Source"
            newsDescription.text = currentArticle.description ?: "No description"
            newsContent.text = currentArticle.content ?: getString(R.string.no_content_available)

            // Format date
            currentArticle.publishedAt?.let { dateString ->
                try {
                    val inputFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    val outputFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                    val date = inputFormat.parse(dateString)
                    newsDate.text = date?.let { outputFormat.format(it) } ?: dateString
                } catch (_: Exception) {
                    try {
                        val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.getDefault())
                        val outputFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                        val date = inputFormat.parse(dateString)
                        newsDate.text = date?.let { outputFormat.format(it) } ?: dateString
                    } catch (_: Exception) {
                        newsDate.text = dateString
                    }
                }
            }

            // Load image with Glide
            currentArticle.imageUrl?.let { imageUrl ->
                if (imageUrl.isNotBlank()) {
                    Glide.with(requireContext())
                        .load(imageUrl)
                        .placeholder(R.drawable.ic_news_placeholder)
                        .error(R.drawable.ic_news_placeholder)
                        .into(newsImage)
                } else {
                    newsImage.setImageResource(R.drawable.ic_news_placeholder)
                }
            } ?: run {
                newsImage.setImageResource(R.drawable.ic_news_placeholder)
            }
        }
    }

    private fun setupClickListeners() {
        val currentArticle = article ?: return
        binding.readFullButton.setOnClickListener {
            currentArticle.url?.let { url ->
                openInApp(url)
            }
        }

        binding.favoriteFab.setOnClickListener {
            toggleFavorite()
        }
    }

    private fun observeFavoriteStatus() {
        val currentArticle = article ?: return
        viewModel.favoriteUrls.observe(viewLifecycleOwner) { urls ->
            currentArticle.url?.let { url ->
                updateFavoriteIcon(urls.contains(url))
            }
        }

        // Initial check
        lifecycleScope.launch {
            currentArticle.url?.let { url ->
                val isFavorite = viewModel.isFavorite(url)
                updateFavoriteIcon(isFavorite)
            }
        }
    }

    private fun observeTranslations() {
        val currentArticle = article ?: return
        viewModel.translations.observe(viewLifecycleOwner) { map ->
            val translated = currentArticle.url?.let { map[it] } ?: return@observe
            translated.title?.let { binding.newsTitle.text = it }
            translated.description?.let { binding.newsDescription.text = it }
            translated.content?.let { binding.newsContent.text = it }
        }
        viewModel.ensureContentTranslation(currentArticle)
    }

    private fun toggleFavorite() {
        val currentArticle = article ?: return
        if (currentArticle.url.isNullOrBlank()) return

        lifecycleScope.launch {
            viewModel.toggleFavorite(currentArticle)
        }
    }


    private fun updateFavoriteIcon(isFavorite: Boolean) {
        binding.favoriteFab.setImageResource(
            if (isFavorite) {
                R.drawable.ic_favorite_filled
            } else {
                R.drawable.ic_favorite_border
            }
        )
    }

    private fun openInApp(url: String) {
        try {
            val action = DetailFragmentDirections.actionDetailFragmentToArticleWebFragment(url)
            findNavController().navigate(action)
        } catch (_: Exception) {
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
