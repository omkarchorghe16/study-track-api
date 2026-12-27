package com.studytrack.api.llm;

import com.studytrack.api.llm.LlmDtos.LlmConnectionCheck;
import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;
import com.studytrack.api.llm.LlmDtos.LlmConnectionTestResponse;
import com.studytrack.api.llm.LlmDtos.LlmProviderResponse;
import com.studytrack.api.llm.LlmDtos.LlmSettingsRequest;
import com.studytrack.api.llm.LlmDtos.LlmSettingsResponse;
import com.studytrack.api.llm.LlmDtos.LlmUsageResponse;
import com.studytrack.api.user.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The LLM each user imports with: their saved row in {@code llm_settings}, or the {@code app.llm}
 * defaults. Switching provider or model needs no code change, only new settings. A provider an admin has
 * switched off is never called, whatever the settings say.
 */
@Service
public class LlmSettingsService {
    private final LlmSettingsRepository llmSettingsRepository;
    private final LlmProperties llmProperties;
    private final LlmClientFactory llmClientFactory;
    private final CurrentUser currentUser;

    private final LlmProviderSwitchRepository switchRepository;
    private final LlmProviderPauses pauses;
    private final LlmMetrics llmMetrics;
    private final LlmUsage llmUsage;

    public LlmSettingsService(LlmSettingsRepository llmSettingsRepository, LlmProperties llmProperties,
                              LlmClientFactory llmClientFactory, CurrentUser currentUser,
                              LlmProviderSwitchRepository switchRepository, LlmProviderPauses pauses,
                              LlmMetrics llmMetrics, LlmUsage llmUsage) {
        this.llmUsage = llmUsage;
        this.llmMetrics = llmMetrics;
        this.pauses = pauses;
        this.switchRepository = switchRepository;
        this.llmSettingsRepository = llmSettingsRepository;
        this.llmProperties = llmProperties;
        this.llmClientFactory = llmClientFactory;
        this.currentUser = currentUser;
    }

    /** What a user's import will use; {@code enabled} false means imports are switched off. */
    public record ImportLlmSettings(LlmConnectionSettings connection, boolean enabled) {
    }

    @Transactional(readOnly = true)
    public LlmSettingsResponse getSettings() {
        Optional<LlmSettingsEntity> saved = llmSettingsRepository.findByUserId(currentUser.getUserId());
        ImportLlmSettings settings = toImportSettings(saved);
        LlmConnectionSettings shown = findUsable(settings.connection());
        return new LlmSettingsResponse(shown.provider(), shown.model(), shown.baseUrl(), settings.enabled(),
                saved.isPresent(), listProviders(),
                listChain(settings.connection()).stream().map(LlmConnectionSettings::provider).distinct().toList());
    }

    /** Admin only: what each model of each provider was asked today, and its daily limit where the provider tells it. */
    public List<LlmUsageResponse> listUsage() {
        currentUser.requireAdmin("see the AI usage");
        LlmConnectionSettings saved =
                toImportSettings(llmSettingsRepository.findByUserId(currentUser.getUserId())).connection();
        return Arrays.stream(LlmProvider.values()).flatMap(provider -> listModels(provider, saved)).map(connection -> {
            LlmModel model = LlmModel.of(connection);
            LlmUsage.Snapshot today = llmUsage.find(model);
            return new LlmUsageResponse(model.provider(), model.name(), today.requests(), today.failedRequests(), today.tokens(),
                    today.dailyLimit(), today.remaining(), today.toldAt(),
                    today.lastFailure(), today.lastFailedAt(), pauses.findPausedUntil(model));
        }).toList();
    }

    /** Admin only: switches on exactly these providers and every other one off. */
    @Transactional
    public LlmSettingsResponse replaceProviderSwitches(Set<LlmProvider> enabled) {
        currentUser.requireAdmin("choose the AI providers");
        Arrays.stream(LlmProvider.values())
                .forEach(provider -> switchRepository.save(provider, enabled.contains(provider)));
        pauses.clear();
        return getSettings();
    }

    @Transactional
    public LlmSettingsResponse replaceSettings(LlmSettingsRequest request) {
        long userId = currentUser.getUserId();
        if (switchRepository.findSwitchedOff().contains(request.provider())) {
            throw new IllegalArgumentException(describeSwitchedOff(request.provider()));
        }
        LlmSettingsEntity settings = llmSettingsRepository.findByUserId(userId)
                .orElseGet(() -> new LlmSettingsEntity(userId));
        settings.setProvider(request.provider());
        settings.setModel(request.model().strip());
        settings.setBaseUrl(normalizeBaseUrl(request.baseUrl()));
        settings.setEnabled(request.enabled() == null || request.enabled());
        llmSettingsRepository.saveAndFlush(settings);
        return getSettings();
    }

    /**
     * Checks the given settings (unsaved form values), or the saved ones when {@code request} is null.
     * Failures are reported in the response, not as an error status.
     */
    @Transactional(readOnly = true)
    public LlmConnectionTestResponse testConnection(LlmSettingsRequest request) {
        LlmConnectionSettings connection = request == null
                ? findUsable(toImportSettings(llmSettingsRepository.findByUserId(currentUser.getUserId())).connection())
                : new LlmConnectionSettings(request.provider(), request.model().strip(),
                        baseUrlOrDefault(request.provider(), normalizeBaseUrl(request.baseUrl())));
        if (switchRepository.findSwitchedOff().contains(connection.provider())) {
            return new LlmConnectionTestResponse(false, describeSwitchedOff(connection.provider()),
                    connection.provider(), connection.model());
        }
        LlmConnectionCheck check;
        try {
            check = llmClientFactory.createClient(connection).testConnection();
        } catch (LlmException exception) {
            check = new LlmConnectionCheck(false, exception.getMessage());
        }
        return new LlmConnectionTestResponse(check.ok(), check.message(), connection.provider(), connection.model());
    }

    /** What a new AI call of {@code userId} asks first: the head of the fallback chain. */
    @Transactional(readOnly = true)
    public ImportLlmSettings findImportSettings(long userId) {
        ImportLlmSettings saved = toImportSettings(llmSettingsRepository.findByUserId(userId));
        List<LlmConnectionSettings> chain = listChain(saved.connection());
        return chain.isEmpty()
                ? new ImportLlmSettings(saved.connection(), false)
                : new ImportLlmSettings(chain.getFirst(), saved.enabled());
    }

    /**
     * The connection for a job recorded with {@code provider} and {@code model}: the user's base URL
     * when they still use that provider, otherwise the provider's default.
     */
    @Transactional(readOnly = true)
    public LlmConnectionSettings findJobConnection(long userId, LlmProvider provider, String model) {
        LlmConnectionSettings current = toImportSettings(llmSettingsRepository.findByUserId(userId)).connection();
        String baseUrl = current.provider() == provider ? current.baseUrl() : llmProperties.defaultBaseUrl(provider);
        return new LlmConnectionSettings(provider, model, baseUrl);
    }

    /** A client that falls back along the chain; {@code connection} supplies the model of its own provider. */
    public LlmClient createClient(LlmConnectionSettings connection) {
        List<LlmConnectionSettings> chain = listChain(connection);
        if (chain.isEmpty()) {
            throw new LlmException(LlmException.Reason.CONFIGURATION,
                    "No AI provider is switched on. Switch one on in Settings.");
        }
        // Built at once when nothing can be fallen back to, so a missing key is reported before any work starts.
        if (chain.size() == 1 && chain.getFirst().equals(connection)) {
            llmClientFactory.createClient(connection);
        }
        return new FallbackLlmClient(chain, llmClientFactory, pauses, llmMetrics, llmUsage);
    }

    /** Largest document chunk that every provider in the chain accepts. */
    public int maxChunkTokens(LlmProvider provider) {
        LlmConnectionSettings connection = new LlmConnectionSettings(provider, llmProperties.defaultModel(provider),
                llmProperties.defaultBaseUrl(provider));
        return listChain(connection).stream()
                .mapToInt(each -> llmProperties.maxChunkTokens(each.provider())).min()
                .orElseGet(() -> llmProperties.maxChunkTokens(provider));
    }

    /** Largest chunk for the provider a call would ask first now, leaving out paused ones. */
    public int nextMaxChunkTokens(LlmConnectionSettings connection) {
        return listChain(connection).stream()
                .filter(each -> !pauses.isPaused(LlmModel.of(each))).findFirst()
                .map(each -> llmProperties.maxChunkTokens(each.provider()))
                .orElseGet(() -> llmProperties.maxChunkTokens(connection.provider()));
    }

    /**
     * The configured order, without providers that are switched off or have no key, with every model of a provider before
     * the next provider and {@code saved} first of its own. A saved provider outside the order comes last. With no usable provider it is {@code saved} alone, which
     * then reports why. Empty when that one is switched off too.
     */
    private List<LlmConnectionSettings> listChain(LlmConnectionSettings saved) {
        Set<LlmProvider> off = switchRepository.findSwitchedOff();
        List<LlmProvider> order = llmProperties.fallbackOrder();
        List<LlmConnectionSettings> chain = new ArrayList<>(order.stream()
                .distinct()
                .filter(provider -> !off.contains(provider))
                .filter(provider -> !provider.isApiKeyRequired() || llmProperties.apiKey(provider) != null)
                .flatMap(provider -> listModels(provider, saved))
                .toList());
        if (!off.contains(saved.provider()) && (chain.isEmpty() || !order.contains(saved.provider()))) {
            chain.add(saved);
        }
        return chain;
    }

    /** {@code saved}, or the first provider of the chain when its provider is switched off. */
    private LlmConnectionSettings findUsable(LlmConnectionSettings saved) {
        if (!switchRepository.findSwitchedOff().contains(saved.provider())) {
            return saved;
        }
        return listChain(saved).stream().findFirst().orElse(saved);
    }

    /** The provider's configured models, after {@code saved} when that is one of this provider. */
    private Stream<LlmConnectionSettings> listModels(LlmProvider provider, LlmConnectionSettings saved) {
        boolean isSaved = provider == saved.provider();
        String baseUrl = isSaved ? saved.baseUrl() : llmProperties.defaultBaseUrl(provider);
        // A saved model replaces the default one, unless the provider has several to fall back to.
        List<String> configured = llmProperties.models(provider);
        Stream<LlmConnectionSettings> models = configured.stream().skip(isSaved && configured.size() == 1 ? 1 : 0)
                .map(model -> new LlmConnectionSettings(provider, model, baseUrl));
        return isSaved ? Stream.concat(Stream.of(saved), models).distinct() : models;
    }

    private static String describeSwitchedOff(LlmProvider provider) {
        return provider + " is switched off. Switch it on under AI providers first.";
    }

    private ImportLlmSettings toImportSettings(Optional<LlmSettingsEntity> saved) {
        if (saved.isEmpty()) {
            LlmProvider provider = llmProperties.provider();
            return new ImportLlmSettings(new LlmConnectionSettings(provider, llmProperties.defaultModel(provider),
                    llmProperties.defaultBaseUrl(provider)), true);
        }
        LlmSettingsEntity settings = saved.get();
        return new ImportLlmSettings(new LlmConnectionSettings(settings.getProvider(), settings.getModel(),
                baseUrlOrDefault(settings.getProvider(), settings.getBaseUrl())), settings.isEnabled());
    }

    private String baseUrlOrDefault(LlmProvider provider, String baseUrl) {
        return baseUrl != null ? baseUrl : llmProperties.defaultBaseUrl(provider);
    }

    private List<LlmProviderResponse> listProviders() {
        Set<LlmProvider> off = switchRepository.findSwitchedOff();
        return Arrays.stream(LlmProvider.values())
                .map(provider -> new LlmProviderResponse(provider, llmProperties.defaultModel(provider),
                        llmProperties.defaultBaseUrl(provider), provider.isApiKeyRequired(),
                        llmProperties.apiKey(provider) != null, !off.contains(provider)))
                .toList();
    }

    /**
     * Blank means the provider default. Otherwise an http(s) URL with a host and no user info, query or
     * fragment (credentials never go in URLs); a trailing slash is removed.
     */
    static String normalizeBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return null;
        }
        String trimmed = baseUrl.strip();
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException exception) {
            throw new IllegalArgumentException("Base URL is not a valid URL");
        }
        boolean httpScheme = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
        if (!httpScheme || uri.getHost() == null) {
            throw new IllegalArgumentException("Base URL must start with http:// or https:// and name a host");
        }
        if (uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("Base URL must not contain a user name, password, query or fragment");
        }
        return trimmed.replaceAll("/+$", "");
    }
}
