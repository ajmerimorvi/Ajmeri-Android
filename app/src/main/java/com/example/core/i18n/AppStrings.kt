package com.example.core.i18n

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage

@Immutable
data class AppStrings(
    val appName: String,
    val appSubtitle: String,
    val languageGujaratiShort: String,
    val languageEnglishShort: String,
    val languageSwitchCd: String,
    // Auth
    val loginTitle: String,
    val loginSubtitle: String,
    val loginModeMember: String,
    val loginModeAdmin: String,
    val memberIdentifierLabel: String,
    val memberIdentifierPlaceholder: String,
    val adminEmailLabel: String,
    val adminEmailPlaceholder: String,
    val passwordLabel: String,
    val passwordPlaceholder: String,
    val showPasswordCd: String,
    val hidePasswordCd: String,
    val signInButton: String,
    val signingInLabel: String,
    val checkingSessionLabel: String,
    val signOutCd: String,
    val configPlaceholderTitle: String,
    val configPlaceholderMessage: String,
    val errorEmptyIdentifier: String,
    val errorEmptyEmail: String,
    val errorInvalidEmail: String,
    val errorEmptyPassword: String,
    val errorConfigMissing: String,
    val errorProfileRoleMissing: String,
    val errorLoginFailed: String,
    // Roles
    val roleSuperAdmin: String,
    val roleSubAdmin: String,
    val roleMember: String,
    // Navigation tabs
    val tabDirectory: String,
    val tabEvents: String,
    val tabBusiness: String,
    val tabMore: String,
    // Directory
    val directoryTitle: String,
    val directorySearchPlaceholder: String,
    val directoryClearSearchCd: String,
    val directoryLoadMore: String,
    val directoryLoading: String,
    val directoryEmptyTitle: String,
    val directoryEmptyMessage: String,
    val directoryErrorTitle: String,
    val directoryRetry: String,
    val fieldSubCaste: String,
    val fieldVillage: String,
    val fieldArea: String,
    val fieldOccupation: String,
    val fieldMembersCount: String,
    // Directory Filters, Sort & View Mode
    val filterButtonCd: String,
    val filterSheetTitle: String,
    val filterAllOption: String,
    val filterSubCasteLabel: String,
    val filterVillageCityLabel: String,
    val filterAreaLabel: String,
    val filterAreaPlaceholder: String,
    val filterOccupationLabel: String,
    val filterOccupationPlaceholder: String,
    val filterApply: String,
    val filterClear: String,
    val filterOptionsLoading: String,
    val sortLabel: String,
    val sortName: String,
    val sortRecent: String,
    val sortUpdated: String,
    val sortCity: String,
    val sortSubCaste: String,
    val viewModeCardsCd: String,
    val viewModeListCd: String,
    // Family Profile Screen
    val profileScreenTitle: String,
    val profileBackCd: String,
    val profileShareCd: String,
    val profileShareLabel: String,
    val profileLoading: String,
    val profileErrorTitle: String,
    val profileFatherName: String,
    val profileSubCaste: String,
    val profileVillageCity: String,
    val profileArea: String,
    val profileAddress: String,
    val profileMobileNumbers: String,
    val profileCall: String,
    val profileWhatsApp: String,
    val profileOpenInMaps: String,
    val profileFamilyCode: String,
    // Coming soon tabs
    val comingSoonBadge: String,
    val eventsComingSoonMessage: String,
    val businessComingSoonMessage: String,
    val moreComingSoonMessage: String,
) {
    fun roleLabel(role: UserRole): String = when (role) {
        UserRole.SUPER_ADMIN -> roleSuperAdmin
        UserRole.SUB_ADMIN -> roleSubAdmin
        UserRole.MEMBER -> roleMember
    }
}

val GujaratiStrings = AppStrings(
    appName = "અજમેરી સમાજ",
    appSubtitle = "Ajmeri Community",
    languageGujaratiShort = "ગુજરાતી",
    languageEnglishShort = "EN",
    languageSwitchCd = "ભાષા બદલો",
    // Auth
    loginTitle = "સ્વાગત છે",
    loginSubtitle = "આગળ વધવા માટે તમારા ખાતામાં લૉગિન કરો",
    loginModeMember = "સભ્ય",
    loginModeAdmin = "એડમિન",
    memberIdentifierLabel = "મોબાઇલ નંબર અથવા મેમ્બર આઈડી",
    memberIdentifierPlaceholder = "દા.ત. 9876543210 અથવા AJM-1042",
    adminEmailLabel = "ઇમેઇલ સરનામું",
    adminEmailPlaceholder = "admin@ajmericommunity.org",
    passwordLabel = "પાસવર્ડ",
    passwordPlaceholder = "તમારો પાસવર્ડ દાખલ કરો",
    showPasswordCd = "પાસવર્ડ બતાવો",
    hidePasswordCd = "પાસવર્ડ છુપાવો",
    signInButton = "લૉગિન કરો",
    signingInLabel = "લૉગિન થઈ રહ્યું છે...",
    checkingSessionLabel = "સત્ર તપાસાઈ રહ્યું છે...",
    signOutCd = "લૉગઆઉટ",
    configPlaceholderTitle = "Supabase સેટઅપ બાકી છે",
    configPlaceholderMessage = "સાચા SUPABASE_URL અને SUPABASE_ANON_KEY ને AI Studio Secrets અથવા SupabaseConfig.kt માં ઉમેરો.",
    errorEmptyIdentifier = "કૃપા કરીને મોબાઇલ નંબર અથવા મેમ્બર આઈડી દાખલ કરો.",
    errorEmptyEmail = "કૃપા કરીને ઇમેઇલ સરનામું દાખલ કરો.",
    errorInvalidEmail = "કૃપા કરીને માન્ય ઇમેઇલ સરનામું દાખલ કરો.",
    errorEmptyPassword = "કૃપા કરીને પાસવર્ડ દાખલ કરો.",
    errorConfigMissing = "Supabase URL અને anon key હજી પ્લેસહોલ્ડર છે. કૃપા કરીને SupabaseConfig.kt અથવા Secrets માં સેટ કરો.",
    errorProfileRoleMissing = "તમારી પ્રોફાઇલ અથવા રોલ profiles ટેબલમાંથી ચકાસી શકાયા નથી.",
    errorLoginFailed = "લૉગિન નિષ્ફળ ગયું. કૃપા કરીને વિગતો તપાસીને ફરી પ્રયાસ કરો.",
    // Roles
    roleSuperAdmin = "સુપર એડમિન",
    roleSubAdmin = "સબ એડમિન",
    roleMember = "સભ્ય",
    // Navigation tabs
    tabDirectory = "ડિરેક્ટરી",
    tabEvents = "કાર્યક્રમો",
    tabBusiness = "વ્યવસાય",
    tabMore = "વધુ",
    // Directory
    directoryTitle = "કુટુંબ ડિરેક્ટરી",
    directorySearchPlaceholder = "નામ, ગામ, વિસ્તાર અથવા વ્યવસાય શોધો...",
    directoryClearSearchCd = "શોધ સાફ કરો",
    directoryLoadMore = "વધુ લોડ કરો",
    directoryLoading = "કુટુંબો લોડ થઈ રહ્યા છે...",
    directoryEmptyTitle = "કોઈ કુટુંબ મળ્યું નથી",
    directoryEmptyMessage = "તમારી શોધ સાથે મેળ ખાતું કોઈ પરિણામ મળ્યું નથી.",
    directoryErrorTitle = "ડિરેક્ટરી લોડ થઈ શકી નથી",
    directoryRetry = "ફરી પ્રયાસ કરો",
    fieldSubCaste = "અટક / પેટા-જ્ઞાતિ",
    fieldVillage = "ગામ",
    fieldArea = "વિસ્તાર",
    fieldOccupation = "વ્યવસાય",
    fieldMembersCount = "સભ્યો",
    // Directory Filters, Sort & View Mode
    filterButtonCd = "ફિલ્ટર",
    filterSheetTitle = "ફિલ્ટર કરો",
    filterAllOption = "બધા",
    filterSubCasteLabel = "અટક / પેટા-જ્ઞાતિ",
    filterVillageCityLabel = "ગામ / શહેર",
    filterAreaLabel = "વિસ્તાર",
    filterAreaPlaceholder = "વિસ્તાર દાખલ કરો",
    filterOccupationLabel = "વ્યવસાય",
    filterOccupationPlaceholder = "વ્યવસાય દાખલ કરો",
    filterApply = "લાગુ કરો",
    filterClear = "સાફ કરો",
    filterOptionsLoading = "વિકલ્પો લોડ થઈ રહ્યા છે...",
    sortLabel = "ક્રમ",
    sortName = "નામ (A-Z)",
    sortRecent = "નવીનતમ",
    sortUpdated = "તાજેતરમાં અપડેટ",
    sortCity = "ગામ / શહેર",
    sortSubCaste = "પેટા-જ્ઞાતિ",
    viewModeCardsCd = "કાર્ડ વ્યૂ",
    viewModeListCd = "કોમ્પેક્ટ લિસ્ટ વ્યૂ",
    // Family Profile Screen
    profileScreenTitle = "કુટુંબ પ્રોફાઇલ",
    profileBackCd = "પાછા જાઓ",
    profileShareCd = "શેર કરો",
    profileShareLabel = "શેર કરો",
    profileLoading = "કુટુંબની વિગતો લોડ થઈ રહી છે...",
    profileErrorTitle = "વિગતો લોડ થઈ શકી નથી",
    profileFatherName = "પિતાનું નામ",
    profileSubCaste = "અટક / પેટા-જ્ઞાતિ",
    profileVillageCity = "ગામ / શહેર",
    profileArea = "વિસ્તાર",
    profileAddress = "સરનામું",
    profileMobileNumbers = "મોબાઇલ નંબર",
    profileCall = "કૉલ કરો",
    profileWhatsApp = "WhatsApp",
    profileOpenInMaps = "મેપ્સમાં ખોલો",
    profileFamilyCode = "ફેમિલી કોડ",
    // Coming soon tabs
    comingSoonBadge = "ટૂંક સમયમાં",
    eventsComingSoonMessage = "સમાજના આગામી કાર્યક્રમો અને મેળાવડા અહીં ટૂંક સમયમાં ઉપલબ્ધ થશે.",
    businessComingSoonMessage = "સમાજના વ્યવસાયો અને સેવાઓની યાદી અહીં ટૂંક સમયમાં ઉપલબ્ધ થશે.",
    moreComingSoonMessage = "વધુ સુવિધાઓ અને સેટિંગ્સ અહીં ટૂંક સમયમાં ઉમેરવામાં આવશે.",
)

val EnglishStrings = AppStrings(
    appName = "Ajmeri Community",
    appSubtitle = "અજમેરી સમાજ",
    languageGujaratiShort = "ગુજરાતી",
    languageEnglishShort = "EN",
    languageSwitchCd = "Switch language",
    // Auth
    loginTitle = "Welcome",
    loginSubtitle = "Sign in to access your community account",
    loginModeMember = "Member",
    loginModeAdmin = "Admin",
    memberIdentifierLabel = "Mobile Number or Member ID",
    memberIdentifierPlaceholder = "e.g. 9876543210 or AJM-1042",
    adminEmailLabel = "Email Address",
    adminEmailPlaceholder = "admin@ajmericommunity.org",
    passwordLabel = "Password",
    passwordPlaceholder = "Enter your password",
    showPasswordCd = "Show password",
    hidePasswordCd = "Hide password",
    signInButton = "Sign In",
    signingInLabel = "Signing in...",
    checkingSessionLabel = "Checking session...",
    signOutCd = "Sign out",
    configPlaceholderTitle = "Supabase Configuration Needed",
    configPlaceholderMessage = "Set SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets or SupabaseConfig.kt.",
    errorEmptyIdentifier = "Please enter your mobile number or Member ID.",
    errorEmptyEmail = "Please enter your email address.",
    errorInvalidEmail = "Please enter a valid email address.",
    errorEmptyPassword = "Please enter your password.",
    errorConfigMissing = "Supabase URL and anon key are still placeholders. Configure them in SupabaseConfig.kt or Secrets.",
    errorProfileRoleMissing = "Unable to verify your role from the profiles table.",
    errorLoginFailed = "Sign in failed. Please check your credentials and try again.",
    // Roles
    roleSuperAdmin = "Super Admin",
    roleSubAdmin = "Sub Admin",
    roleMember = "Member",
    // Navigation tabs
    tabDirectory = "Directory",
    tabEvents = "Events",
    tabBusiness = "Business",
    tabMore = "More",
    // Directory
    directoryTitle = "Family Directory",
    directorySearchPlaceholder = "Search by name, village, area, or occupation...",
    directoryClearSearchCd = "Clear search",
    directoryLoadMore = "Load More",
    directoryLoading = "Loading families...",
    directoryEmptyTitle = "No families found",
    directoryEmptyMessage = "Try adjusting your search query to see matching community families.",
    directoryErrorTitle = "Could not load directory",
    directoryRetry = "Retry",
    fieldSubCaste = "Sub-caste",
    fieldVillage = "Village",
    fieldArea = "Area",
    fieldOccupation = "Occupation",
    fieldMembersCount = "Members",
    // Directory Filters, Sort & View Mode
    filterButtonCd = "Filter",
    filterSheetTitle = "Filters",
    filterAllOption = "All",
    filterSubCasteLabel = "Sub-caste",
    filterVillageCityLabel = "Village / City",
    filterAreaLabel = "Area",
    filterAreaPlaceholder = "Enter area",
    filterOccupationLabel = "Occupation",
    filterOccupationPlaceholder = "Enter occupation",
    filterApply = "Apply",
    filterClear = "Clear",
    filterOptionsLoading = "Loading options...",
    sortLabel = "Sort",
    sortName = "Name (A-Z)",
    sortRecent = "Recent",
    sortUpdated = "Recently Updated",
    sortCity = "Village / City",
    sortSubCaste = "Sub-caste",
    viewModeCardsCd = "Card view",
    viewModeListCd = "Compact list view",
    // Family Profile Screen
    profileScreenTitle = "Family Profile",
    profileBackCd = "Navigate back",
    profileShareCd = "Share family",
    profileShareLabel = "Share",
    profileLoading = "Loading family details...",
    profileErrorTitle = "Could not load family details",
    profileFatherName = "Father's Name",
    profileSubCaste = "Sub-caste",
    profileVillageCity = "Village / City",
    profileArea = "Area",
    profileAddress = "Address",
    profileMobileNumbers = "Mobile Numbers",
    profileCall = "Call",
    profileWhatsApp = "WhatsApp",
    profileOpenInMaps = "Open in Maps",
    profileFamilyCode = "Family Code",
    // Coming soon tabs
    comingSoonBadge = "Coming Soon",
    eventsComingSoonMessage = "Upcoming community gatherings and events will appear here soon.",
    businessComingSoonMessage = "Community business listings and services will appear here soon.",
    moreComingSoonMessage = "Additional community tools and preferences will appear here soon.",
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.GUJARATI -> GujaratiStrings
    AppLanguage.ENGLISH -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf { GujaratiStrings }

@Composable
fun LanguageTogglePill(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val strings = LocalAppStrings.current

    Surface(
        modifier = modifier.testTag("language_toggle_pill"),
        shape = CircleShape,
        color = colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            LanguageOptionChip(
                label = strings.languageGujaratiShort,
                selected = currentLanguage == AppLanguage.GUJARATI,
                onClick = { onSelectLanguage(AppLanguage.GUJARATI) },
                testTag = "lang_option_gu",
            )
            LanguageOptionChip(
                label = strings.languageEnglishShort,
                selected = currentLanguage == AppLanguage.ENGLISH,
                onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                testTag = "lang_option_en",
            )
        }
    }
}

@Composable
private fun LanguageOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .minimumInteractiveComponentSize()
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag),
        shape = CircleShape,
        color = if (selected) colorScheme.primary else colorScheme.surfaceContainerLow,
        contentColor = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}
