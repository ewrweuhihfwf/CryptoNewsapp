package com.example.cryptonews.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cryptonews.data.api.models.NewsArticle
//import com.example.cryptonews.data.api.models.Source
import com.example.cryptonews.data.database.entities.FavoriteNewsEntity
import com.example.cryptonews.databinding.FragmentFavoritesBinding
import com.example.cryptonews.ui.adapters.NewsAdapter
import kotlinx.coroutines.launch
import androidx.fragment.app.activityViewModels
import com.example.cryptonews.ui.NewsViewModel


class FavoritesFragment : Fragment() {
    private var _binding: FragmentFavoritesBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: NewsAdapter
    private val viewModel: NewsViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFavoritesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        observeFavorites()
    }

    private fun setupRecyclerView() {
        adapter = NewsAdapter(
            onItemClick = { navigateToDetail(it) },
            onFavoriteClick = { toggleFavorite(it) },
            onBind = { viewModel.ensurePreviewTranslation(it) }
        )

        binding.favoritesRecyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@FavoritesFragment.adapter
            setHasFixedSize(true)
        }
    }

    private fun observeFavorites() {
        viewModel.favorites.observe(viewLifecycleOwner) { favorites ->
            val articles = favorites.map { entityToArticle(it) }
            adapter.updateList(articles)

            if (articles.isEmpty()) {
                binding.emptyText.visibility = View.VISIBLE
                binding.favoritesRecyclerView.visibility = View.GONE
            } else {
                binding.emptyText.visibility = View.GONE
                binding.favoritesRecyclerView.visibility = View.VISIBLE
            }
        }

        viewModel.translations.observe(viewLifecycleOwner) { translations ->
            adapter.updateTranslations(translations)
        }
    }

    private fun entityToArticle(entity: FavoriteNewsEntity): NewsArticle {
        return NewsArticle(
            articleId = entity.articleId,
            title = entity.title,
            url = entity.url,
            keywords = null,
            creator = if (entity.author != null) listOf(entity.author) else null,
            videoUrl = null,
            description = entity.description,
            content = entity.content,
            publishedAt = entity.publishedAt,
            imageUrl = entity.imageUrl,
            sourceId = null,
            sourcePriority = null,
            sourceName = entity.sourceName,
            sourceUrl = null,
            sourceIcon = null,
            language = null,
            country = null,
            category = null,
            aiTag = null,
            sentiment = null,
            sentimentStats = null,
            aiRegion = null
        )
    }

    private fun navigateToDetail(article: NewsArticle) {
        try {
            val action = FavoritesFragmentDirections.actionFavoritesFragmentToDetailFragment(article)
            findNavController().navigate(action)
        } catch (_: Exception) {
        }
    }

    private fun toggleFavorite(article: NewsArticle) {
        lifecycleScope.launch {
            try {
                viewModel.toggleFavorite(article)
            } catch (_: Exception) {
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
