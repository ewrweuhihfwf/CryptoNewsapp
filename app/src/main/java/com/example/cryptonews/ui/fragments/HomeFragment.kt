package com.example.cryptonews.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.cryptonews.R
import com.example.cryptonews.data.api.models.NewsArticle
import com.example.cryptonews.databinding.FragmentHomeBinding
import com.example.cryptonews.ui.adapters.NewsAdapter
import com.example.cryptonews.utils.Constants
import com.example.cryptonews.utils.NewsPreferences
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import androidx.fragment.app.activityViewModels
import com.example.cryptonews.ui.NewsViewModel


class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var newsAdapter: NewsAdapter
    private val viewModel: NewsViewModel by activityViewModels()

    private val favoriteUrls = mutableSetOf<String>()
    private val languageOptions = listOf(
        LanguageOption(R.string.language_en, "en"),
        LanguageOption(R.string.language_ru, "ru"),
        LanguageOption(R.string.language_ka, "ka"),
        LanguageOption(R.string.language_all, Constants.LANGUAGES)
    )
    private val dateOptions = listOf(
        DateOption(R.string.filter_date_all, NewsPreferences.DATE_ALL),
        DateOption(R.string.filter_date_24h, NewsPreferences.DATE_24H),
        DateOption(R.string.filter_date_7d, NewsPreferences.DATE_7D),
        DateOption(R.string.filter_date_30d, NewsPreferences.DATE_30D)
    )
    private val coinOptions = listOf(
        CoinOption(R.string.coin_bitcoin, "btc"),
        CoinOption(R.string.coin_ethereum, "eth"),
        CoinOption(R.string.coin_bnb, "bnb"),
        CoinOption(R.string.coin_solana, "sol"),
        CoinOption(R.string.coin_xrp, "xrp"),
        CoinOption(R.string.coin_cardano, "ada"),
        CoinOption(R.string.coin_dogecoin, "doge"),
        CoinOption(R.string.coin_polkadot, "dot"),
        CoinOption(R.string.coin_litecoin, "ltc"),
        CoinOption(R.string.coin_toncoin, "ton")
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSwipeRefresh()
        observeViewModel()
        setupMenu()
        loadNews()
    }

    private fun setupRecyclerView() {
        newsAdapter = NewsAdapter(
            onItemClick = { navigateToDetail(it) },
            onFavoriteClick = { toggleFavorite(it) },
            onBind = { viewModel.ensurePreviewTranslation(it) }
        )

        binding.newsRecyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = newsAdapter
            setHasFixedSize(true)
        }
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefreshLayout.setOnRefreshListener {
            loadNews()
        }
    }

    private fun observeViewModel() {
        viewModel.newsList.observe(viewLifecycleOwner) { articles ->
            binding.progressBar.visibility = View.GONE
            binding.swipeRefreshLayout.isRefreshing = false
            newsAdapter.updateList(articles)
            binding.emptyText.visibility = if (articles.isEmpty()) View.VISIBLE else View.GONE
        }

        viewModel.favoriteUrls.observe(viewLifecycleOwner) { urls ->
            favoriteUrls.clear()
            favoriteUrls.addAll(urls)
            newsAdapter.updateFavorites(favoriteUrls)
        }

        viewModel.translations.observe(viewLifecycleOwner) { translations ->
            newsAdapter.updateTranslations(translations)
        }

        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            if (viewModel.getCurrentPage() == 0) {
                binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
            }
            binding.swipeRefreshLayout.isRefreshing = isLoading
        }

        viewModel.errorMessage.observe(viewLifecycleOwner) { error ->
            if (error != null) {
                binding.errorLayout.root.visibility = View.VISIBLE
                binding.errorLayout.errorMessage.text = error
            } else {
                binding.errorLayout.root.visibility = View.GONE
            }
        }
    }

    private fun loadNews() {
        viewModel.refreshNews()
    }

    private fun setupMenu() {
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.top_app_menu, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                return when (menuItem.itemId) {
                    R.id.action_language -> {
                        showLanguageDialog()
                        true
                    }
                    R.id.action_date_filter -> {
                        showDateFilterDialog()
                        true
                    }
                    R.id.action_coin_filter -> {
                        showCoinFilterDialog()
                        true
                    }
                    R.id.action_reset_filters -> {
                        resetFilters()
                        true
                    }
                    else -> false
                }
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    private fun showLanguageDialog() {
        val labels = languageOptions.map { getString(it.labelRes) }.toTypedArray()
        val current = NewsPreferences.getLanguage(requireContext())
        val selectedIndex = languageOptions.indexOfFirst { it.value == current }.let {
            if (it >= 0) it else 0
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.language_dialog_title)
            .setSingleChoiceItems(labels, selectedIndex) { dialog, which ->
                val selected = languageOptions[which]
                NewsPreferences.setLanguage(requireContext(), selected.value)
                viewModel.setLanguage(selected.value)
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showDateFilterDialog() {
        val labels = dateOptions.map { getString(it.labelRes) }.toTypedArray()
        val current = NewsPreferences.getDateFilter(requireContext())
        val selectedIndex = dateOptions.indexOfFirst { it.value == current }.let {
            if (it >= 0) it else 0
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.filter_date_title)
            .setSingleChoiceItems(labels, selectedIndex) { dialog, which ->
                val selected = dateOptions[which]
                NewsPreferences.setDateFilter(requireContext(), selected.value)
                viewModel.setDateFilter(selected.value)
                dialog.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showCoinFilterDialog() {
        val labels = coinOptions.map { getString(it.labelRes) }.toTypedArray()
        val selectedIds = NewsPreferences.getCoinFilters(requireContext()).toMutableSet()
        val checked = BooleanArray(coinOptions.size) { index ->
            selectedIds.contains(coinOptions[index].id)
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.filter_coins_title)
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                val id = coinOptions[which].id
                if (isChecked) {
                    selectedIds.add(id)
                } else {
                    selectedIds.remove(id)
                }
            }
            .setPositiveButton(R.string.filter_apply) { _, _ ->
                NewsPreferences.setCoinFilters(requireContext(), selectedIds)
                viewModel.setCoinFilters(selectedIds)
            }
            .setNeutralButton(R.string.filter_clear) { _, _ ->
                NewsPreferences.setCoinFilters(requireContext(), emptySet())
                viewModel.setCoinFilters(emptySet())
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun resetFilters() {
        NewsPreferences.reset(requireContext())
        viewModel.resetFilters()
    }

    private fun navigateToDetail(article: NewsArticle) {
        try {
            val action = HomeFragmentDirections.actionHomeFragmentToDetailFragment(article)
            findNavController().navigate(action)
        } catch (e: Exception) {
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

    private data class LanguageOption(val labelRes: Int, val value: String)
    private data class DateOption(val labelRes: Int, val value: String)
    private data class CoinOption(val labelRes: Int, val id: String)
}
