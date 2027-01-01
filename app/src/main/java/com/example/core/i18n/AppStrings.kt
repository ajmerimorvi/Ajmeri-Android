package com.example.core.i18n

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.model.UserRole
import com.example.core.preferences.AppLanguage

@Immutable
interface AppStrings {
    val appName: String
    val appSubtitle: String
    val languageGujaratiShort: String
    val languageEnglishShort: String
    val languageSwitchCd: String
    // Auth
    val loginTitle: String
    val loginSubtitle: String
    val loginModeMember: String
    val loginModeAdmin: String
    val memberIdentifierLabel: String
    val memberIdentifierPlaceholder: String
    val adminEmailLabel: String
    val adminEmailPlaceholder: String
    val passwordLabel: String
    val passwordPlaceholder: String
    val showPasswordCd: String
    val hidePasswordCd: String
    val signInButton: String
    val signingInLabel: String
    val checkingSessionLabel: String
    val signOutCd: String
    val configPlaceholderTitle: String
    val configPlaceholderMessage: String
    val errorEmptyIdentifier: String
    val errorEmptyEmail: String
    val errorInvalidEmail: String
    val errorEmptyPassword: String
    val errorConfigMissing: String
    val errorProfileRoleMissing: String
    val errorLoginFailed: String
    // Roles
    val roleSuperAdmin: String
    val roleSubAdmin: String
    val roleMember: String
    // Navigation tabs
    val tabDirectory: String
    val tabEvents: String
    val tabBusiness: String
    val tabMore: String
    // Directory
    val directoryTitle: String
    val directorySearchPlaceholder: String
    val directoryClearSearchCd: String
    val directoryLoadMore: String
    val directoryLoading: String
    val directoryEmptyTitle: String
    val directoryEmptyMessage: String
    val directoryErrorTitle: String
    val directoryRetry: String
    val fieldSubCaste: String
    val fieldVillage: String
    val fieldArea: String
    val fieldOccupation: String
    val fieldMembersCount: String
    // Directory Filters, Sort & View Mode
    val filterButtonCd: String
    val filterSheetTitle: String
    val filterAllOption: String
    val filterSubCasteLabel: String
    val filterVillageCityLabel: String
    val filterAreaLabel: String
    val filterAreaPlaceholder: String
    val filterOccupationLabel: String
    val filterOccupationPlaceholder: String
    val filterApply: String
    val filterClear: String
    val filterOptionsLoading: String
    fun activeFiltersCountLabel(count: Int): String
    val sortLabel: String
    val sortName: String
    val sortRecent: String
    val sortUpdated: String
    val sortCity: String
    val sortSubCaste: String
    val viewModeCardsCd: String
    val viewModeListCd: String
    // Family Profile Screen
    val profileScreenTitle: String
    val profileBackCd: String
    val profileShareCd: String
    val profileShareLabel: String
    val profileLoading: String
    val profileErrorTitle: String
    val profileFatherName: String
    val profileSubCaste: String
    val profileVillageCity: String
    val profileArea: String
    val profileAddress: String
    val profileMobileNumbers: String
    val profileCall: String
    val profileWhatsApp: String
    val profileOpenInMaps: String
    val profileFamilyCode: String
    // Directory Phase 3 — Persons & Person Profile
    val segmentFamilies: String
    val segmentPersons: String
    val personsLoading: String
    val personsEmptyTitle: String
    val personsEmptyMessage: String
    val personProfileTitle: String
    val personProfileNotAvailable: String
    val personDeceasedBadge: String
    val personGender: String
    val personDateOfBirth: String
    val personDateOfDeath: String
    val personBiography: String
    val personRelativesSection: String
    val personRelativesParents: String
    val personRelativesSpouse: String
    val personRelativesChildren: String
    val personFamiliesSection: String
    val personPrimaryFamilyBadge: String
    // Family Tree (Phase 4)
    val familyTreeButton: String
    val viewFamilyTreeButton: String
    val treeSearchTitle: String
    val treeSearchPlaceholder: String
    val treeMyTreeButton: String
    val treeMyTreeSubtitle: String
    val treeSearchPromptTitle: String
    val treeSearchPromptMessage: String
    val treeSearchEmptyTitle: String
    val treeSearchEmptyMessage: String
    val treeSearchLoading: String
    val treeSearchErrorTitle: String
    val treeScreenTitle: String
    val treeLoading: String
    val treeErrorTitle: String
    val treeEmptyTitle: String
    val treeEmptyMessage: String
    val treeLimitWarning: String
    val treeRangeCloseFamily: String
    val treeRangeExtendedFamily: String
    val treeRangeFullLineage: String
    val treeViewModeLabel: String
    val treeViewModeFull: String
    val treeViewModeAncestors: String
    val treeViewModeDescendants: String
    val treeGenUpFormat: String
    val treeGenGreatGrandparents: String
    val treeGenGrandparents: String
    val treeGenParents: String
    val treeGenSameGeneration: String
    val treeGenChildren: String
    val treeGenGrandchildren: String
    val treeGenDownFormat: String
    val treeBadgeRoot: String
    val treeBadgeSpouse: String
    val treeActionOpenProfile: String
    val treeActionMakeRoot: String
    val treeNoBiography: String
    // Family Tree visual views & exports (Phase 14B)
    val treeViewTabTree: String
    val treeViewTabList: String
    val treeOrientationHorizontal: String
    val treeOrientationVertical: String
    val treeOrientationToggleCd: String
    val treeBadgeMe: String
    val treeControlZoomInCd: String
    val treeControlZoomOutCd: String
    val treeControlFitCd: String
    val treeControlCenterRootCd: String
    val treeControlGoToMe: String
    val treeControlFullScreenCd: String
    val treeControlExitFullScreenCd: String
    val treeSheetFocusHere: String
    val treeSheetViewProfile: String
    val treeSheetTapRelativeHint: String
    val treeExportMenuCd: String
    val treeExportPdf: String
    val treeExportCsv: String
    val treeExportCommunity: String
    val treeExportWorkingPdf: String
    val treeExportWorkingCsv: String
    val treeExportCommunityProgressFormat: String
    val treeExportPdfTitleFormat: String
    val treeExportPdfFooter: String
    val treeExportFailed: String
    val treeExportEmptyCommunity: String
    val treeExportShareChooser: String
    // Events (Phase 5)
    val eventsTitle: String
    val eventsSearchPlaceholder: String
    val eventsFilterMyFamily: String
    val eventsFilterCommunity: String
    val eventsFilterInvited: String
    val eventsFilterCalendar: String
    val eventsCategoryLabel: String
    val eventsCategoryAll: String
    val eventsCategoryWedding: String
    val eventsCategoryEngagement: String
    val eventsCategoryBirth: String
    val eventsCategoryDeathAnnouncement: String
    val eventsCategoryBesanu: String
    val eventsCategoryReligious: String
    val eventsCategoryOther: String
    val eventsStatusCancelled: String
    val eventsLoading: String
    val eventsEmptyTitle: String
    val eventsEmptyMessage: String
    val eventsErrorTitle: String
    val eventsCalendarPrevMonthCd: String
    val eventsCalendarNextMonthCd: String
    val eventsCalendarNoEventsOnDay: String
    val eventDetailTitle: String
    val eventDetailLoading: String
    val eventDetailErrorTitle: String
    val eventDetailNotFound: String
    val eventDetailDateTime: String
    val eventDetailVenue: String
    val eventDetailAddress: String
    val eventDetailDescription: String
    val eventActionAddToCalendar: String
    val eventActionOpenInMaps: String
    val eventActionShare: String
    val eventRsvpSectionTitle: String
    val eventRsvpLoading: String
    val eventRsvpGoing: String
    val eventRsvpMaybe: String
    val eventRsvpDeclined: String
    val eventRsvpGuestsLabel: String
    val eventRsvpGuestsDecreaseCd: String
    val eventRsvpGuestsIncreaseCd: String
    val eventRsvpNoteLabel: String
    val eventRsvpNotePlaceholder: String
    val eventRsvpSaveButton: String
    val eventRsvpSavingLabel: String
    val eventRsvpClearButton: String
    val eventRsvpSavedFeedback: String
    val eventRsvpClearedFeedback: String
    val eventRsvpSummaryTitle: String
    val eventRsvpGuestsTotalFormat: String
    val eventRsvpResponsesTitle: String
    // Business (Phase 6)
    val businessTitle: String
    val businessSearchPlaceholder: String
    val businessChipEmergency: String
    val businessChipVerified: String
    val businessChipHomeBased: String
    val businessBadgeVerified: String
    val businessBadge24x7: String
    val businessBadgeHomeBased: String
    val businessBadgeDelivery: String
    val businessBadgeOnline: String
    val businessSortRecommended: String
    val businessSortNewest: String
    val businessSortContacted: String
    val businessFilterCategoryLabel: String
    val businessFilterListingTypeLabel: String
    val businessFilterServiceModeLabel: String
    val businessFilterCityLabel: String
    val businessFilterCityPlaceholder: String
    val businessFilterPincodeLabel: String
    val businessFilterPincodePlaceholder: String
    val businessCatMedical: String
    val businessCatGrocery: String
    val businessCatClothing: String
    val businessCatTuition: String
    val businessCatBeauty: String
    val businessCatHomeRepair: String
    val businessCatFood: String
    val businessCatRealEstate: String
    val businessCatTransport: String
    val businessCatProfessional: String
    val businessCatOther: String
    val businessTypeShop: String
    val businessTypeService: String
    val businessTypeProfession: String
    val businessTypeFreelancer: String
    val businessTypeStartup: String
    val businessModeOffline: String
    val businessModeOnline: String
    val businessModeBoth: String
    val businessLoading: String
    val businessEmptyTitle: String
    val businessEmptyMessage: String
    val businessErrorTitle: String
    val businessDetailTitle: String
    val businessDetailLoading: String
    val businessDetailErrorTitle: String
    val businessDetailNotAvailable: String
    val businessDetailPhotosTitle: String
    val businessDetailDescription: String
    val businessDetailCategory: String
    val businessDetailListingType: String
    val businessDetailWorkingHours: String
    val businessDetailYearEstablished: String
    val businessDetailPincode: String
    val businessDetailPhone: String
    val businessDetailEmail: String
    val businessDetailWebsite: String
    val businessActionRecommend: String
    val businessActionRecommended: String
    val businessMoreOptionsCd: String
    val businessReportMenuItem: String
    val businessReportDialogTitle: String
    val businessReportReasonLabel: String
    val businessReportReasonPlaceholder: String
    val businessReportMinCharsError: String
    val businessReportSubmit: String
    val businessReportCancel: String
    val businessReportThankYou: String
    // More Tab, Account, Notifications & Trust (Phase 7)
    val moreTitle: String
    val moreMenuNotifications: String
    val moreMenuNotificationsSubtitle: String
    val moreMenuTrust: String
    val moreMenuTrustSubtitle: String
    val moreMenuAccount: String
    val moreMenuAccountSubtitle: String
    val moreMenuLanguage: String
    val moreMenuLanguageSubtitle: String
    val moreMenuTheme: String
    val themeDialogTitle: String
    val themeSystemDefault: String
    val themeLight: String
    val themeDark: String
    val loginToggleThemeToLightCd: String
    val loginToggleThemeToDarkCd: String
    val moreMenuLogout: String
    val moreMenuLogoutSubtitle: String
    val logoutConfirmTitle: String
    val logoutConfirmMessage: String
    val logoutConfirmAction: String
    // Account Screen
    val accountTitle: String
    val accountFullName: String
    val accountEmail: String
    val accountMobile: String
    val accountMemberId: String
    val accountRole: String
    val accountAppVersion: String
    val accountDeleteTitle: String
    val accountDeleteSubtitle: String
    val accountDeleteDialogTitle: String
    val accountDeleteDialogMessage: String
    val accountDialogOk: String
    // Notifications Screen
    val notificationsTitle: String
    val notificationsMarkAllRead: String
    val notificationsLoading: String
    val notificationsErrorTitle: String
    val notificationsEmptyTitle: String
    val notificationsEmptyMessage: String
    val notificationsJustNow: String
    val notificationsMinutesAgoFormat: String
    val notificationsHoursAgoFormat: String
    val notificationsDaysAgoFormat: String
    val notificationsOpenEventHint: String
    val notificationsOpenTrustHint: String
    // Trust Screen
    val trustTitle: String
    val trustTabOverview: String
    val trustTabLedger: String
    val trustTabTrustees: String
    val trustTabReports: String
    val trustLoading: String
    val trustErrorTitle: String
    val trustEmptyTitle: String
    val trustEmptyMessage: String
    val trustProfileSectionTitle: String
    val trustRegistrationNo: String
    val trustRegistrationDate: String
    val trustAddress: String
    val trustReg12aNo: String
    val trustReg80gNo: String
    val trustReg80gValidUntil: String
    val trustFundsSectionTitle: String
    val trustBalanceLabel: String
    val trustBalanceAsOfFormat: String
    val trustFyCreditsLabel: String
    val trustFyDebitsLabel: String
    val trustAnnualTargetLabel: String
    val trustLedgerFundLabel: String
    val trustLedgerDirectionLabel: String
    val trustLedgerDirectionAll: String
    val trustLedgerDirectionCredit: String
    val trustLedgerDirectionDebit: String
    val trustLedgerFyLabel: String
    val trustLedgerCategoryLabel: String
    val trustLedgerMonthLabel: String
    val trustLedgerReversalBadge: String
    val trustLedgerVoucherFormat: String
    val trustLedgerEmptyTitle: String
    val trustLedgerEmptyMessage: String
    val trustTrusteesEmptyTitle: String
    val trustTrusteesEmptyMessage: String
    val trustTrusteeTermLabel: String
    val trustTrusteePresent: String
    val trustReportsEmptyTitle: String
    val trustReportsEmptyMessage: String
    val trustReportsFinancialYearFormat: String
    val trustReportsOpening: String
    val trustProfileNotSetUp: String
    val trustFundsEmpty: String
    val copyErrorButton: String
    val errorCopiedFeedback: String
    // Phase 8: Trust Donate & Student Aid
    val trustTabDonate: String
    val trustTabStudentAid: String
    val trustDonateFundTitle: String
    val trustDonateNotSetUp: String
    val trustDonateRaisedLabel: String
    val trustDonateDisbursedLabel: String
    val trustDonateStudentsLabel: String
    val trustDonateDonorsLabel: String
    val trustDonateHowToPayTitle: String
    val trustDonatePayWithUpi: String
    val trustDonateNoUpiApp: String
    val trustDonateUpiIdLabel: String
    val trustDonateBankNameLabel: String
    val trustDonateAccountNameLabel: String
    val trustDonateAccountNoLabel: String
    val trustDonateIfscLabel: String
    val trustDonateQrCaption: String
    val trustDonateCopyAction: String
    val trustDonateIHavePaidTitle: String
    val trustDonateAmountLabel: String
    val trustDonateDatePaidLabel: String
    val trustDonateUtrLabel: String
    val trustDonateUtrHint: String
    val trustDonatePanLabel: String
    val trustDonatePanHint: String
    val trustDonateShowNameLabel: String
    val trustDonateShowAmountLabel: String
    val trustDonateSubmitButton: String
    val trustDonateSubmitting: String
    val trustDonateSuccessMessage: String
    val trustDonateErrAmount: String
    val trustDonateErrDate: String
    val trustDonateErrUtr: String
    val trustDonateErrPan: String
    val trustDonateMyDonationsTitle: String
    val trustDonateMyDonationsEmpty: String
    val trustDonateStatusSubmitted: String
    val trustDonateStatusConfirmed: String
    val trustDonateStatusRejected: String
    val trustDonateStatusWithdrawn: String
    val trustDonateReceiptFormat: String
    val trustDonateRejectReasonFormat: String
    val trustDonateWithdrawButton: String
    val trustDonateWithdrawConfirmTitle: String
    val trustDonateWithdrawConfirmMessage: String
    val trustDonateDonorWallTitle: String
    val trustDonateDonorWallEmpty: String
    val trustAidGuidelinesTitle: String
    val trustAidNotConfigured: String
    val trustAidClosedBanner: String
    val trustAidSummaryTitle: String
    val trustAidAppsReceivedLabel: String
    val trustAidStudentsHelpedLabel: String
    val trustAidTotalDisbursedLabel: String
    val trustAidSummaryEmpty: String
    val trustAidMyAppsTitle: String
    val trustAidMyAppsEmpty: String
    val trustAidRequestedLabel: String
    val trustAidApprovedLabel: String
    val trustAidDecisionNoteLabel: String
    val trustAidWithdrawConfirmTitle: String
    val trustAidWithdrawConfirmMessage: String
    val trustAidStatusSubmitted: String
    val trustAidStatusUnderReview: String
    val trustAidStatusApproved: String
    val trustAidStatusRejected: String
    val trustAidStatusWithdrawn: String
    val trustAidStatusDisbursed: String
    val trustAidApplyButton: String
    val trustAidHideFormButton: String
    val trustAidFormTitle: String
    val trustAidRelationLabel: String
    val trustAidRelSelf: String
    val trustAidRelParent: String
    val trustAidRelGuardian: String
    val trustAidRelOther: String
    val trustAidStudentNameLabel: String
    val trustAidCourseLabel: String
    val trustAidAcademicYearLabel: String
    val trustAidInstitutionLabel: String
    val trustAidAmountNeededLabel: String
    val trustAidMaxAmountHintFormat: String
    val trustAidPurposeLabel: String
    val trustAidPurposeTuition: String
    val trustAidPurposeHostel: String
    val trustAidPurposeBooks: String
    val trustAidPurposeExamFee: String
    val trustAidPurposeTransport: String
    val trustAidPurposeOther: String
    val trustAidNeedStatementLabel: String
    val trustAidNeedStatementHint: String
    val trustAidFamilyIncomeLabel: String
    val trustAidIncomeBelow1L: String
    val trustAidIncome1L3L: String
    val trustAidIncome3L5L: String
    val trustAidIncomeAbove5L: String
    val trustAidIncomePreferNot: String
    val trustAidContactPhoneLabel: String
    val trustAidPayeeDetailsLabel: String
    val trustAidDocumentsTitle: String
    val trustAidDocumentsHint: String
    val trustAidAddDocumentButton: String
    val trustAidChooseFileButton: String
    val trustAidDocTypeMarksheet: String
    val trustAidDocTypeFeeReceipt: String
    val trustAidDocTypeIncomeProof: String
    val trustAidDocTypeIdProof: String
    val trustAidDocTypeOther: String
    val trustAidDeclarationText: String
    val trustAidSubmitButton: String
    val trustAidSubmitting: String
    val trustAidSuccessMessage: String
    val trustAidPartialDocsWarning: String
    val trustAidErrStudentName: String
    val trustAidErrCourse: String
    val trustAidErrAcademicYear: String
    val trustAidErrInstitution: String
    val trustAidErrAmountMin: String
    val trustAidErrAmountMaxFormat: String
    val trustAidErrNeedStatement: String
    val trustAidErrPhone: String
    val trustAidErrFileTooLarge: String
    val trustAidErrFileUnreadable: String
    val trustAidErrDeclaration: String
    val trustAidConfirmDialogCancel: String
    // Phase 9: Admin Part 1
    val moreMenuAdmin: String
    val moreMenuAdminSubtitle: String
    val adminDashboardTitle: String
    val adminDashboardSummaryTitle: String
    val adminDashboardActionsTitle: String
    val adminDashboardRefreshCd: String
    val adminDashboardEmptyStats: String
    val adminTileAddFamily: String
    val adminTileAddFamilySubtitle: String
    val adminTileCorrections: String
    val adminTileCorrectionsSubtitle: String
    val adminTileArchiveBin: String
    val adminTileArchiveBinSubtitle: String
    val adminAddFamilyTitle: String
    val adminEditFamilyTitle: String
    val adminFamilySectionBasic: String
    val adminFamilySectionLocation: String
    val adminFamilySectionMobiles: String
    val adminFamilySectionOccupations: String
    val adminFieldHeadNameGu: String
    val adminFieldHeadNameEn: String
    val adminFieldFatherNameGu: String
    val adminFieldFatherNameEn: String
    val adminFieldSubCasteGu: String
    val adminFieldSubCasteEn: String
    val adminFieldVillageCityGu: String
    val adminFieldVillageCityEn: String
    val adminFieldAreaGu: String
    val adminFieldAreaEn: String
    val adminFieldAddressGu: String
    val adminFieldAddressEn: String
    val adminFieldHomeMapUrl: String
    val adminFieldMobileNumber: String
    val adminFieldMobileLabel: String
    val adminAddMobileButton: String
    val adminFieldOccupationType: String
    val adminOccTypeBusiness: String
    val adminOccTypeJob: String
    val adminOccTypeProfession: String
    val adminOccTypeOther: String
    val adminFieldOccTitleGu: String
    val adminFieldOccTitleEn: String
    val adminFieldOccOrgGu: String
    val adminFieldOccOrgEn: String
    val adminAddOccupationButton: String
    val adminFamilyCreateButton: String
    val adminFamilySaveButton: String
    val adminFamilySaving: String
    val adminFamilyCreatedFormat: String
    val adminFamilySaved: String
    val adminErrHeadNameRequired: String
    val adminErrHomeMapHttps: String
    val adminDuplicateTitle: String
    val adminDuplicateSubtitle: String
    val adminDuplicateMatchedPrefix: String
    val adminDuplicateMatchedName: String
    val adminDuplicateMatchedMobile: String
    val adminDuplicateMatchedVillage: String
    val adminDuplicateMatchedArea: String
    val adminDuplicateCreateAnyway: String
    val profileEditAction: String
    val profileAdminActionsCd: String
    val profileActionArchive: String
    val profileActionMoveToBin: String
    val profileArchiveConfirmTitle: String
    val profileArchiveConfirmMessage: String
    val profileBinConfirmTitle: String
    val profileBinConfirmMessage: String
    val profileSuggestCorrectionButton: String
    val archiveBinTitle: String
    val archiveTabArchived: String
    val archiveTabRecycleBin: String
    val archiveTabDeletedPeople: String
    val archiveEmptyTitle: String
    val archiveEmptyMessage: String
    val binEmptyTitle: String
    val binEmptyMessage: String
    val archiveUpdatedAtFormat: String
    val binDeletedAtFormat: String
    val adminRestoreButton: String
    val adminDeleteForeverButton: String
    val adminDeleteForeverTitle: String
    val adminDeleteForeverMessage: String
    val adminDeleteForeverPlaceholder: String
    val deletedPeopleSearchPlaceholder: String
    val deletedPeopleEmptyMessage: String
    val deletedPeopleReasonFormat: String
    val deletedPeopleRestoredBanner: String
    val deletedPeoplePermDeletedBanner: String
    val deletedPersonDeleteForeverMessage: String
    val suggestCorrectionTitle: String
    val suggestCorrectionNoteLabel: String
    val suggestCorrectionNoteHint: String
    val suggestCorrectionSubmitButton: String
    val suggestCorrectionNoChangesError: String
    val suggestCorrectionSuccessMessage: String
    val correctionsInboxTitle: String
    val correctionsFilterAll: String
    val correctionsStatusSubmitted: String
    val correctionsStatusSubAdminRecommended: String
    val correctionsStatusSubAdminRejected: String
    val correctionsStatusApproved: String
    val correctionsStatusRejected: String
    val correctionsEmptyTitle: String
    val correctionsEmptyMessage: String
    val correctionDetailTitle: String
    val correctionMemberNoteTitle: String
    val correctionSubAdminNoteTitle: String
    val correctionDecisionNoteTitle: String
    val correctionChangesTableTitle: String
    val correctionColField: String
    val correctionColCurrent: String
    val correctionColRequested: String
    val correctionReviewNoteLabel: String
    val correctionDecisionNoteLabel: String
    val correctionActionRecommend: String
    val correctionActionDoNotRecommend: String
    val correctionActionApprove: String
    val correctionActionReject: String
    val correctionApproveConfirmTitle: String
    val correctionApproveConfirmMessage: String
    // Phase 10: Admin Part 2 — Persons & Relationships
    val adminTilePersonManagement: String
    val adminTilePersonManagementSubtitle: String
    val adminTileRelationships: String
    val adminTileRelationshipsSubtitle: String
    val personMgmtTitle: String
    val personMgmtSearchPlaceholder: String
    val personMgmtAddButton: String
    val personMgmtAddTitle: String
    val personMgmtDetailTitle: String
    val personMgmtEmptyTitle: String
    val personMgmtEmptyMessage: String
    val personMgmtTabDetails: String
    val personMgmtTabMobiles: String
    val personMgmtTabPrivacy: String
    val personMgmtTabFamilies: String
    val personMgmtTabAccount: String
    val personFieldFirstNameGu: String
    val personFieldFirstNameEn: String
    val personFieldMiddleNameGu: String
    val personFieldMiddleNameEn: String
    val personFieldLastNameGu: String
    val personFieldLastNameEn: String
    val personFieldGender: String
    val personGenderMale: String
    val personGenderFemale: String
    val personGenderOther: String
    val personGenderUnknown: String
    val personGenderNote: String
    val personFieldDob: String
    val personFieldDod: String
    val personFieldIsDeceased: String
    val personFieldBioGu: String
    val personFieldBioEn: String
    val personFieldStatus: String
    val personStatusActive: String
    val personStatusArchived: String
    val personStatusDeceased: String
    val personAssignedFamilyLabel: String
    val personSelectFamilyButton: String
    val personPickerFamilyTitle: String
    val personPickerFamilySearchHint: String
    val personPickerFamilyEmpty: String
    val personCreateButton: String
    val personSaveButton: String
    val personCreatedBanner: String
    val personUpdatedBanner: String
    val personErrNameRequired: String
    val personErrGenderRequired: String
    val personErrFamilyRequired: String
    val personDateSelectPlaceholder: String
    val personDateClearCd: String
    val personDateOk: String
    val personMobilesEmptyTitle: String
    val personMobilesEmptyMessage: String
    val personMobilesAddButton: String
    val personMobilesEditTitle: String
    val personMobilesAddTitle: String
    val personMobilesVisibilityLabel: String
    val personVisibilityPublic: String
    val personVisibilityMembers: String
    val personVisibilityPrivate: String
    val personMobilesInvalidError: String
    val personMobilesDeleteTitle: String
    val personMobilesDeleteMessage: String
    val personMobilesDeleteButton: String
    val personPrivacyHeader: String
    val personPrivacyFieldName: String
    val personPrivacyFieldGender: String
    val personPrivacyFieldDob: String
    val personPrivacyFieldDod: String
    val personPrivacyFieldPhoto: String
    val personPrivacyFieldBio: String
    val personPrivacyFieldMobile: String
    val personFamiliesEmptyTitle: String
    val personFamiliesEmptyMessage: String
    val personFamiliesAddButton: String
    val personFamiliesSetPrimary: String
    val personFamiliesPrimaryBadge: String
    val personFamiliesDeleteTitle: String
    val personFamiliesDeleteMessage: String
    val personAccountEmptyTitle: String
    val personAccountEmptyMessage: String
    val personAccountLinkButton: String
    val personAccountPickerTitle: String
    val personAccountPickerSearchHint: String
    val personAccountPickerEmpty: String
    val personAccountVerifyButton: String
    val personAccountVerifyTitle: String
    val personAccountVerifyMessage: String
    val personAccountDeleteTitle: String
    val personAccountDeleteMessage: String
    val personAccountRejectTitle: String
    val personAccountNoteLabel: String
    val deletePersonButton: String
    val deletePersonDialogTitle: String
    val deletePersonImpactLoading: String
    val deletePersonImpactSummaryTitle: String
    val deletePersonImpactApprovedFamilyLinks: String
    val deletePersonImpactPendingFamilyLinks: String
    val deletePersonImpactApprovedRelationships: String
    val deletePersonImpactMobileNumbers: String
    val deletePersonImpactVerifiedAccounts: String
    val deletePersonImpactOwnedActiveBusinesses: String
    val deletePersonLinkedAccountNote: String
    val deletePersonReasonLabel: String
    val deletePersonReasonPlaceholder: String
    val deletePersonExplanation: String
    val deletePersonConfirmButton: String
    val personMovedToRecycleBinBannerFormat: String
    val relationshipsTitle: String
    val relationshipsTabRequests: String
    val relationshipsTabList: String
    val relationshipsTabAddPropose: String
    val relTypeParentChild: String
    val relTypeSpouse: String
    val relTypeParentChildHint: String
    val relScopePending: String
    val relScopeHistory: String
    val relActionAdd: String
    val relActionChange: String
    val relActionEnd: String
    val relActionRemove: String
    val relActionAddLong: String
    val relActionChangeLong: String
    val relActionEndLong: String
    val relActionRemoveLong: String
    val relRequestsEmptyTitle: String
    val relRequestsEmptyMessage: String
    val relRequesterFormat: String
    val relRequesterNoteTitle: String
    val relValidPeriodLabel: String
    val relDecideApproveTitle: String
    val relDecideApproveMessage: String
    val relDecideRejectTitle: String
    val relDecideRejectMessage: String
    val relReviewRecommendTitle: String
    val relReviewDoNotRecommendTitle: String
    val relListSearchPlaceholder: String
    val relListStatusAll: String
    val relListStatusApproved: String
    val relListStatusPending: String
    val relListShowingFormat: String
    val relListEmptyTitle: String
    val relListEmptyMessage: String
    val relListActionChange: String
    val relListActionEnd: String
    val relListActionRemove: String
    val relAddActionLabel: String
    val relAddExistingLabel: String
    val relAddSelectExistingButton: String
    val relAddExistingPickerTitle: String
    val relAddPersonALabel: String
    val relAddPersonAParentLabel: String
    val relAddPersonBLabel: String
    val relAddPersonBChildLabel: String
    val relAddSelectPersonButton: String
    val relPersonPickerTitle: String
    val relPersonPickerSearchHint: String
    val relPersonPickerEmpty: String
    val relAddTypeLabel: String
    val relAddValidFromLabel: String
    val relAddValidToLabel: String
    val relAddNoteLabel: String
    val relAddSubmitCreate: String
    val relAddSubmitProposal: String
    val relAddConfirmCreateTitle: String
    val relAddConfirmCreateMessage: String
    val relAddCreatedBanner: String
    val relAddProposalSentBanner: String
    val relErrPersonsRequired: String
    val relErrSamePerson: String
    val relErrExistingRequired: String
    val relDuplicateExistingTitle: String
    // Phase 11: Events Management & Business Management
    val eventsCreateButton: String
    val eventFormCreateTitle: String
    val eventFormEditTitle: String
    val eventFieldTitleGu: String
    val eventFieldTitleEn: String
    val eventFieldDescGu: String
    val eventFieldDescEn: String
    val eventFieldStartAt: String
    val eventFieldEndAt: String
    val eventFieldPickDate: String
    val eventFieldPickTime: String
    val eventFieldVenueGu: String
    val eventFieldVenueEn: String
    val eventFieldAddressGu: String
    val eventFieldAddressEn: String
    val eventFieldImageUrl: String
    val eventFieldEnableRsvp: String
    val eventAudienceTitle: String
    val eventAudienceFamily: String
    val eventAudienceSelected: String
    val eventAudienceCommunity: String
    val eventAudienceReadOnlyHint: String
    val eventAudienceAddFamily: String
    val eventAudienceAddPerson: String
    val eventAudiencePreviewFormat: String
    val eventAudiencePreviewLoading: String
    val eventSaveDraftButton: String
    val eventPublishButton: String
    val eventSaveChangesButton: String
    val eventStatusDraft: String
    val eventErrTitleGuRequired: String
    val eventErrStartRequired: String
    val eventErrEndBeforeStart: String
    val eventErrFamilyRequired: String
    val eventErrTargetsRequired: String
    val eventErrNoChanges: String
    val eventSimilarTitle: String
    val eventSimilarSubtitle: String
    val eventSimilarContinue: String
    val eventSimilarGoBack: String
    val eventManageCd: String
    val eventManageEdit: String
    val eventManagePublish: String
    val eventManageCancel: String
    val eventManageHistory: String
    val eventManageCoOrganizers: String
    val eventPublishConfirmTitle: String
    val eventPublishConfirmMessage: String
    val eventCancelDialogTitle: String
    val eventCancelReasonLabel: String
    val eventCancelConfirmButton: String
    val eventHistoryTitle: String
    val eventHistoryEmptyTitle: String
    val eventHistoryEmptyMessage: String
    val eventCoOrganizersTitle: String
    val eventCoOrganizersAddButton: String
    val eventCoOrganizersSearchHint: String
    val eventCoOrganizersEmptyTitle: String
    val eventCoOrganizersEmptyMessage: String
    val eventCoOrganizersRemoveTitle: String
    val eventCoOrganizersRemoveMessage: String
    val eventCoOrganizersRemoveButton: String
    val businessAddListingButton: String
    val businessFormCreateTitle: String
    val businessFormEditTitle: String
    val businessFieldNameGu: String
    val businessFieldNameEn: String
    val businessFieldSubCategory: String
    val businessFieldDescGu: String
    val businessFieldDescEn: String
    val businessFieldAddressGu: String
    val businessFieldAddressEn: String
    val businessFieldAreaGu: String
    val businessFieldAreaEn: String
    val businessFieldCityGu: String
    val businessFieldCityEn: String
    val businessFieldPincode: String
    val businessFieldMapUrl: String
    val businessFieldPhone: String
    val businessFieldWhatsapp: String
    val businessFieldEmail: String
    val businessFieldWebsite: String
    val businessFieldHomeBased: String
    val businessHomeBasedNotice: String
    val businessFieldWorkingHours: String
    val businessFieldYearEstablished: String
    val businessFieldOffersDelivery: String
    val businessFieldOffersOnline: String
    val businessFieldEmergency24x7: String
    val businessFieldLogoUrl: String
    val businessFieldPhotoUrls: String
    val businessAddPhotoUrlButton: String
    val businessFormSubmitButton: String
    val businessFormSaveButton: String
    val businessCreatedPendingBanner: String
    val businessUpdatedBanner: String
    val businessErrNameGuRequired: String
    val businessErrNameEnRequired: String
    val businessErrContactRequired: String
    val businessErrInvalidPhone: String
    val businessErrInvalidWhatsapp: String
    val businessErrInvalidPincode: String
    val businessErrInvalidMapUrl: String
    val businessErrInvalidWebsite: String
    val businessErrInvalidYearFormat: String
    val businessErrNoChanges: String
    val businessOwnerPanelTitle: String
    val businessOwnerEditButton: String
    val businessStatViews: String
    val businessStatWhatsapp: String
    val businessStatCalls: String
    val businessStatSaves: String
    val businessStatRecommends: String
    val adminTileBusinessListings: String
    val adminTileBusinessListingsSubtitle: String
    val adminBusinessModTitle: String
    val adminBusinessSearchHint: String
    val adminBusinessStatusLive: String
    val adminBusinessStatusPending: String
    val adminBusinessStatusArchived: String
    val adminBusinessStatusRejected: String
    val adminBusinessStatusDraft: String
    val adminBusinessActionVerify: String
    val adminBusinessActionApprove: String
    val adminBusinessActionArchive: String
    val adminBusinessActionReject: String
    val adminBusinessActionMovePending: String
    val adminBusinessRejectDialogTitle: String
    val adminBusinessRejectReasonLabel: String
    val adminBusinessRejectMinChars: String
    val adminBusinessRejectionReasonPrefix: String
    val adminBusinessEmptyTitle: String
    val adminBusinessEmptyMessage: String
    // Trust officer tools (Phase 12)
    val trustTabOfficerTools: String
    val officerChipEntries: String
    val officerChipApprovals: String
    val officerChipDonations: String
    val officerChipStudentAid: String
    val officerChipBalances: String
    val officerNoAccessMessage: String
    val officerEntriesInProgress: String
    val officerEntriesApproved: String
    val officerEntriesAddButton: String
    val officerEntriesEmptyInProgress: String
    val officerEntriesEmptyApproved: String
    val officerFormAddTitle: String
    val officerFormEditTitle: String
    val officerFormFundLabel: String
    val officerFormDateLabel: String
    val officerFormDirectionLabel: String
    val officerFormAmountLabel: String
    val officerFormCategoryLabel: String
    val officerFormDescGuLabel: String
    val officerFormDescEnLabel: String
    val officerFormVoucherLabel: String
    val officerFormInternalRefLabel: String
    val officerFormInternalRefHelper: String
    val officerFormAttachmentLabel: String
    val officerFormAttachmentHint: String
    val officerFormChooseFile: String
    val officerFormChangeFile: String
    val officerFormRemoveFile: String
    val officerFormSaveButton: String
    val officerFormSaving: String
    val officerFormErrFundRequired: String
    val officerFormErrCategoryRequired: String
    val officerFormErrAmountInvalid: String
    val officerFormErrDateFuture: String
    val officerFormErrDateRequired: String
    val officerFormErrFileTooLarge: String
    val officerFormErrFileUnreadable: String
    val officerFormErrStatementFileRequired: String
    val officerFormErrBalanceInvalid: String
    val officerActionEdit: String
    val officerActionSubmitForApproval: String
    val officerActionSubmit: String
    val officerActionWithdraw: String
    val officerActionDelete: String
    val officerActionCreateReversal: String
    val officerActionViewAttachment: String
    val officerActionApprove: String
    val officerActionReject: String
    val officerActionConfirm: String
    val officerActionStartReview: String
    val officerActionRecordPayment: String
    val officerStatusDraft: String
    val officerStatusPendingApproval: String
    val officerStatusApproved: String
    val officerStatusRejected: String
    val officerStatusSubmitted: String
    val officerStatusUnderReview: String
    val officerStatusWithdrawn: String
    val officerStatusDisbursed: String
    val officerDeleteConfirmTitle: String
    val officerDeleteConfirmMessage: String
    val officerApproveConfirmTitle: String
    val officerApproveConfirmMessage: String
    val officerRejectDialogTitle: String
    val officerRejectReasonLabel: String
    val officerRejectReasonRequired: String
    val officerReversalDialogTitle: String
    val officerReversalReasonLabel: String
    val officerReversalReasonMinChars: String
    val officerReversalSentBanner: String
    val officerWaitingAnotherApprover: String
    val officerApprovalsPendingTxns: String
    val officerApprovalsPendingStatements: String
    val officerApprovalsEmpty: String
    val officerApprovalsStatementBalanceLabel: String
    val officerApprovalsAsOfLabel: String
    val officerPledgesEmpty: String
    val officerPledgePaidOnLabel: String
    val officerPledgeUtrLabel: String
    val officerPledgePanLabel: String
    val officerPledgeShowNameLabel: String
    val officerPledgeShowAmountLabel: String
    val officerPledgeYes: String
    val officerPledgeNo: String
    val officerPledgeConfirmTitle: String
    val officerPledgeConfirmMessage: String
    val officerPledgeConfirmedBannerFormat: String
    val officerPledgeRejectTitle: String
    val officerPledgeRejectReasonLabel: String
    val officerAidFilterOpen: String
    val officerAidFilterRejectedWithdrawn: String
    val officerAidFilterDisbursed: String
    val officerAidFilterAll: String
    val officerAidEmpty: String
    val officerAidApplicantLabel: String
    val officerAidPhoneLabel: String
    val officerAidPayeeLabel: String
    val officerAidIncomeLabel: String
    val officerAidPurposeLabel: String
    val officerAidNeedLabel: String
    val officerAidRequestedLabel: String
    val officerAidApprovedLabel: String
    val officerAidDecisionNoteLabel: String
    val officerAidDocumentsToggle: String
    val officerAidDocumentsEmpty: String
    val officerAidSelfNote: String
    val officerAidApprovedAmountLabel: String
    val officerAidApprovedAmountRangeFormat: String
    val officerAidNoteLabel: String
    val officerAidNoteRequiredToReject: String
    val officerAidDisburseTitle: String
    val officerAidDisburseMessage: String
    val officerAidDisbursedBannerFormat: String
    val officerBalancesAddTitle: String
    val officerBalancesAsOfDateLabel: String
    val officerBalancesClosingBalanceLabel: String
    val officerBalancesStatementFileLabel: String
    val officerBalancesSaveSubmitButton: String
    val officerBalancesMyStatements: String
    val officerBalancesEmpty: String
    val officerBalancesSubmittedBanner: String
    val officerRejectionReasonPrefix: String
    // Phase 13: Super Admin setup & Family Visibility
    val adminSuperSectionTitle: String
    val adminTileAccounts: String
    val adminTileAccountsSubtitle: String
    val adminTileAssignments: String
    val adminTileAssignmentsSubtitle: String
    val adminTilePrivacyRules: String
    val adminTilePrivacyRulesSubtitle: String
    val adminTileSubCastes: String
    val adminTileSubCastesSubtitle: String
    val adminTileSearchWords: String
    val adminTileSearchWordsSubtitle: String
    val adminTileSettings: String
    val adminTileSettingsSubtitle: String
    val saFilterAll: String
    val saStatusActive: String
    val saStatusInactive: String
    val saAccountsEmpty: String
    val saLoadMore: String
    val saCreateAccountButton: String
    val saCreateAccountTitle: String
    val saAccountCreatedBanner: String
    val saDeactivateConfirmTitle: String
    val saDeactivateConfirmMessage: String
    val saDeactivateAction: String
    val saDisplayNameLabel: String
    val saRoleLabel: String
    val saLoginIdLabel: String
    val saLoginIdMemberHint: String
    val saLoginIdOptionalLabel: String
    val saEmailRequiredLabel: String
    val saMemberCodeOptionalLabel: String
    val saPasswordLabel: String
    val saConfirmPasswordLabel: String
    val saShowPasswordCd: String
    val saHidePasswordCd: String
    val saResetPasswordButton: String
    val saResetPasswordTitle: String
    val saResetPasswordSuccess: String
    val saErrDisplayName: String
    val saErrPasswordLength: String
    val saErrPasswordMismatch: String
    val saErrMemberCode: String
    val saErrLoginIdRequired: String
    val saErrEmailRequired: String
    val saAssignmentsEmpty: String
    val saAssignmentCreateButton: String
    val saAssignmentCreateTitle: String
    val saAssignmentPickSubAdmin: String
    val saAssignmentPickSubAdminTitle: String
    val saAssignmentScopeTitle: String
    val saAssignmentScopeHint: String
    val saAssignmentPickFamily: String
    val saAssignmentClearFamily: String
    val saAssignmentVillageKeyLabel: String
    val saAssignmentAreaKeyLabel: String
    val saAssignmentPermissionsTitle: String
    val saAssignmentDeleteTitle: String
    val saAssignmentDeleteMessage: String
    val saAssignmentCreatedBanner: String
    val saAssignmentErrSubAdminRequired: String
    val saAssignmentErrScopeRequired: String
    val saPermView: String
    val saPermEdit: String
    val saPermUploadPhoto: String
    val saPermManageMobile: String
    val saPermReviewCorrections: String
    val saPermRestore: String
    val saPrivacyEmpty: String
    val saPrivacyCreateButton: String
    val saPrivacyCreateTitle: String
    val saPrivacyEditTitle: String
    val saPrivacyEnabled: String
    val saPrivacyDisabled: String
    val saPrivacyMatchedPeopleFormat: String
    val saPrivacyRuleNameLabel: String
    val saPrivacyGenderLabel: String
    val saPrivacyVillageLabel: String
    val saPrivacyAnyOption: String
    val saPrivacyFieldsLabel: String
    val saPrivacyVisibilityLabel: String
    val saPrivacyPreviewFormat: String
    val saPrivacyPreviewLoading: String
    val saPrivacySaveButton: String
    val saPrivacySaveApplyButton: String
    val saPrivacyApplyNowButton: String
    val saPrivacyApplyConfirmTitle: String
    val saPrivacyApplyConfirmFormat: String
    val saPrivacyAppliedBannerFormat: String
    val saPrivacySavedBanner: String
    val saPrivacyDeleteTitle: String
    val saPrivacyDeleteMessage: String
    val saPrivacyErrNameRequired: String
    val saPrivacyErrFieldsRequired: String
    val saVisibilityPublic: String
    val saVisibilityMembers: String
    val saVisibilityPrivate: String
    val saFieldMobile: String
    val saFieldPhoto: String
    val saFieldName: String
    val saFieldGender: String
    val saFieldDob: String
    val saFieldDod: String
    val saFieldBiography: String
    val saSubCastesSearchHint: String
    val saSubCastesEmpty: String
    val saSubCastesFamilyCountFormat: String
    val saSubCastesRenameAction: String
    val saSubCastesRenameTitle: String
    val saSubCastesNewGuLabel: String
    val saSubCastesNewEnLabel: String
    val saSubCastesBothRequired: String
    val saSubCastesConfirmTitle: String
    val saSubCastesConfirmFormat: String
    val saSubCastesUpdatedBannerFormat: String
    val saSynonymsEmpty: String
    val saSynonymsTermALabel: String
    val saSynonymsTermBLabel: String
    val saSynonymsAddButton: String
    val saSynonymsErrRequired: String
    val saSynonymsErrSame: String
    val saSynonymsDeleteTitle: String
    val saSynonymsDeleteMessage: String
    val saSettingsFieldSectionTitle: String
    val saSettingsPublicHint: String
    val saSettingsAllowProposals: String
    val saSettingsSaveButton: String
    val saSettingsSavedBanner: String
    val saFieldHeadName: String
    val saFieldFatherName: String
    val saFieldSubCaste: String
    val saFieldVillageCity: String
    val saFieldArea: String
    val saFieldAddress: String
    val saFieldHomeMapUrl: String
    val saFieldMobileNumbers: String
    val saFieldOccupation: String
    val saFieldOccupations: String
    val saFieldPersonProfile: String
    val profileMenuVisibility: String
    val familyVisibilityTitle: String
    val familyVisibilityRecordTitle: String
    val familyVisibilityFieldsTitle: String
    val familyVisibilityPublicConfirmTitle: String
    val familyVisibilityPublicConfirmMessage: String
    val familyVisibilityUpdatedBanner: String
    // Coming soon tabs
    val comingSoonBadge: String
    val eventsComingSoonMessage: String
    val businessComingSoonMessage: String
    val moreComingSoonMessage: String
    // Phase 15 Part A: Guest browsing & Admin bulk import info
    val guestLoginButton: String
    val guestLoginSubtitle: String
    val guestNoResults: String
    val guestLoginToUse: String
    val adminInfoBulkImportTitle: String
    val adminInfoBulkImportSubtitle: String
    // Phase 15 Part B: Synnera public ads & Brand Hub
    val moreMenuSynnera: String
    val moreMenuSynneraSubtitle: String
    val synneraSponsoredLabel: String
    val synneraLearnMore: String
    val synneraDetails: String
    val synneraBrandHubUnavailable: String
    val synneraBrandHubLoading: String
    val synneraContactWebsite: String
    val synneraContactWhatsApp: String
    val synneraContactCall: String
    val synneraOpenBrochureCd: String
    // Phase 16 Part A: Family and person photo upload
    val photoSectionTitle: String
    val photoChangeAction: String
    val photoUploadAction: String
    val photoRemoveAction: String
    val photoUploadingLabel: String
    val photoRemovingLabel: String
    val photoUpdatedBanner: String
    val photoRemovedBanner: String
    val photoNoPhotoHint: String
    val photoRemoveConfirmTitle: String
    val photoRemoveConfirmMessage: String
    val photoErrAdminOnly: String
    val photoErrInvalidType: String
    val photoErrTooLarge: String
    val photoErrUnavailable: String
    val photoErrUploadFailed: String
    // Phase 16 Part B: Member relationship proposals
    val moreMenuSuggestRelationship: String
    val moreMenuSuggestRelationshipSubtitle: String
    val memberRelTitle: String
    val memberRelSubtitle: String
    val memberRelTypeLabel: String
    val memberRelTypeParentChild: String
    val memberRelTypeSpouse: String
    val memberRelParentLabel: String
    val memberRelChildLabel: String
    val memberRelPerson1Label: String
    val memberRelPerson2Label: String
    val memberRelSearchPlaceholder: String
    val memberRelSearchMinCharsHint: String
    val memberRelSearchEmpty: String
    val memberRelNoteLabel: String
    val memberRelNotePlaceholder: String
    val memberRelSubmitButton: String
    val memberRelSubmitting: String
    val memberRelSuccessMessage: String
    val memberRelSuggestAnotherButton: String
    val memberRelErrSelectBoth: String
    val memberRelErrDifferentPeople: String
    val memberRelErrDuplicate: String
    val memberRelRemovePersonCd: String
    // Phase 17 Part A & B: Synnera Admin
    val adminTileSynnera: String
    val adminTileSynneraSubtitle: String
    val synneraAdminTitle: String
    val synneraTabQuickAd: String
    val synneraTabCampaigns: String
    val synneraTabAds: String
    val synneraTabProducts: String
    val synneraTabPlacements: String
    val synneraTabAnalytics: String
    val synneraPlacementDirectoryBanner: String
    val synneraPlacementBrandHub: String
    val synneraPlacementBusinessSponsored: String
    val synneraStatusAll: String
    val synneraStatusDraft: String
    val synneraStatusPendingReview: String
    val synneraStatusApproved: String
    val synneraStatusScheduled: String
    val synneraStatusPublished: String
    val synneraStatusPaused: String
    val synneraStatusRejected: String
    val synneraStatusArchived: String
    val synneraQuickStatusActive: String
    val synneraQuickStatusEnded: String
    val synneraQuickStatusStartsLater: String
    val synneraQuickStatusOff: String
    val synneraActionCreate: String
    val synneraActionEdit: String
    val synneraActionSave: String
    val synneraActionApprove: String
    val synneraActionPublish: String
    val synneraActionSchedule: String
    val synneraActionPause: String
    val synneraActionResume: String
    val synneraActionReject: String
    val synneraActionArchive: String
    val synneraActionAds: String
    val synneraActionRefresh: String
    val synneraActionAddSpecRow: String
    val synneraQuickAdAddButton: String
    val synneraQuickAdCreateTitle: String
    val synneraQuickAdEditTitle: String
    val synneraQuickAdEmpty: String
    val synneraQuickAdShowNow: String
    val synneraQuickAdEndDateOptional: String
    val synneraQuickAdSavedLive: String
    val synneraQuickAdSavedOff: String
    val synneraQuickAdArchiveTitle: String
    val synneraQuickAdArchiveMessage: String
    val synneraCampaignAddButton: String
    val synneraCampaignCreateTitle: String
    val synneraCampaignEditTitle: String
    val synneraCampaignEmpty: String
    val synneraCampaignSlugLabel: String
    val synneraCampaignSlugHint: String
    val synneraCampaignNameLabel: String
    val synneraCampaignStatusLabel: String
    val synneraCampaignStartsAtLabel: String
    val synneraCampaignEndsAtLabel: String
    val synneraCampaignPriorityLabel: String
    val synneraCampaignPlacementsLabel: String
    val synneraCampaignEnabledLabel: String
    val synneraCampaignTransitionConfirmTitle: String
    val synneraCampaignTransitionConfirmMessage: String
    val synneraCampaignRejectReasonLabel: String
    val synneraCampaignRejectReasonError: String
    val synneraAdAddButton: String
    val synneraAdCreateTitle: String
    val synneraAdEditTitle: String
    val synneraAdEmpty: String
    val synneraAdSelectCampaignLabel: String
    val synneraAdNoCampaignsHint: String
    val synneraAdFormatLabel: String
    val synneraAdFormatImage: String
    val synneraAdFormatText: String
    val synneraAdFormatProduct: String
    val synneraAdFormatOffer: String
    val synneraAdTitleGuLabel: String
    val synneraAdTitleEnLabel: String
    val synneraAdBodyGuLabel: String
    val synneraAdBodyEnLabel: String
    val synneraAdCtaGuLabel: String
    val synneraAdCtaEnLabel: String
    val synneraAdImageUrlLabel: String
    val synneraAdImageAltGuLabel: String
    val synneraAdImageAltEnLabel: String
    val synneraAdDestTypeLabel: String
    val synneraAdDestValueLabel: String
    val synneraAdDestBrandHub: String
    val synneraAdDestWebsite: String
    val synneraAdDestWhatsApp: String
    val synneraAdDestPhone: String
    val synneraAdDestProduct: String
    val synneraAdDestBrochure: String
    val synneraAdSortOrderLabel: String
    val synneraErrSlugInvalid: String
    val synneraErrNameRequired: String
    val synneraErrTitleRequired: String
    val synneraErrPlacementRequired: String
    val synneraErrEndBeforeStart: String
    val synneraErrEndMustBeFuture: String
    val synneraErrImageLinkInvalid: String
    val synneraErrHttpsUrlInvalid: String
    val synneraErrWhatsAppInvalid: String
    val synneraErrPhoneInvalid: String
    val synneraErrDestValueRequired: String
    val synneraErrCategoryRequired: String
    val synneraErrInvalidJson: String
    val synneraProductAddButton: String
    val synneraProductCreateTitle: String
    val synneraProductEditTitle: String
    val synneraProductEmpty: String
    val synneraProductNameEnLabel: String
    val synneraProductNameGuLabel: String
    val synneraProductCategoryLabel: String
    val synneraProductDescGuLabel: String
    val synneraProductDescEnLabel: String
    val synneraProductImageUrlLabel: String
    val synneraProductUrlLabel: String
    val synneraProductSpecsTitle: String
    val synneraProductSpecKeyLabel: String
    val synneraProductSpecValueLabel: String
    val synneraPlacementEmpty: String
    val synneraPlacementSettingsJsonLabel: String
    val synneraPlacementEditJsonAction: String
    val synneraPlacementDisableTitle: String
    val synneraPlacementDisableMessage: String
    val synneraPlacementSavedBanner: String
    val synneraAnalyticsAllCampaigns: String
    val synneraAnalyticsCampaignLabel: String
    val synneraAnalyticsFromDate: String
    val synneraAnalyticsToDate: String
    val synneraAnalyticsEmpty: String
    val synneraSavedBanner: String
    // Phase 17 Part C: Brand Hub Content Admin
    val synneraTabDesigns: String
    val synneraTabBrochures: String
    val synneraTabEducation: String
    val synneraTabBrand: String
    val synneraBrandHubVisibilityNote: String
    val synneraPreviewBrandHubButton: String
    val synneraActionHide: String
    val synneraDesignAddButton: String
    val synneraDesignCreateTitle: String
    val synneraDesignEditTitle: String
    val synneraDesignEmpty: String
    val synneraDesignImageUrlLabel: String
    val synneraDesignCaptionGuLabel: String
    val synneraDesignCaptionEnLabel: String
    val synneraDesignCategoryLabel: String
    val synneraBrochureAddButton: String
    val synneraBrochureCreateTitle: String
    val synneraBrochureEditTitle: String
    val synneraBrochureEmpty: String
    val synneraBrochureTitleEnLabel: String
    val synneraBrochureTitleGuLabel: String
    val synneraBrochureLanguageLabel: String
    val synneraBrochureLangGu: String
    val synneraBrochureLangEn: String
    val synneraBrochureLangBoth: String
    val synneraBrochureFileUrlLabel: String
    val synneraBrochureOpenFileButton: String
    val synneraEducationAddButton: String
    val synneraEducationCreateTitle: String
    val synneraEducationEditTitle: String
    val synneraEducationEmpty: String
    val synneraEducationSlugLabel: String
    val synneraEducationBodyGuLabel: String
    val synneraEducationBodyEnLabel: String
    val synneraBrandEmpty: String
    val synneraBrandKeyBrandName: String
    val synneraBrandKeyTagline: String
    val synneraBrandKeyAbout: String
    val synneraBrandKeyWebsite: String
    val synneraBrandKeyWhatsApp: String
    val synneraBrandKeyPhone: String
    val synneraBrandKeyPrimaryColor: String
    val synneraBrandKeyGoldColor: String
    val synneraBrandValueEnLabel: String
    val synneraBrandValueGuLabel: String
    val synneraBrandCardSaved: String
    val synneraErrBrandImageUrlRequired: String
    val synneraErrBrochureFileUrlRequired: String
    val synneraErrTitleEnRequired: String
    val synneraErrBrandWhatsAppDigitsOnly: String
    val synneraErrHexColorInvalid: String
    // Phase 18 Part A: Trust Setup (Super Admin)
    val trustTabSetup: String
    val trustSetupSectionProfile: String
    val trustSetupSectionTrustees: String
    val trustSetupSectionReports: String
    val trustSetupSectionEducationFund: String
    val trustSetupSectionAidSettings: String
    val trustSetupSectionOfficers: String
    val trustSetupSaved: String
    val trustSetupSaveButton: String
    val trustSetupSaving: String
    val trustSetupUploadFileButton: String
    val trustSetupUploadingFile: String
    val trustSetupFileTooLarge: String
    val trustSetupFileUnreadable: String
    val trustSetupCertificateUploaded: String
    val trustSetupProfileNameGu: String
    val trustSetupProfileNameEn: String
    val trustSetupProfileRegNo: String
    val trustSetupProfileRegDate: String
    val trustSetupProfileAddressGu: String
    val trustSetupProfileAddressEn: String
    val trustSetupProfilePanLast4: String
    val trustSetupProfile12aNo: String
    val trustSetupProfile80gNo: String
    val trustSetupProfile80gValidUntil: String
    val trustSetupProfileCertLabel: String
    val trustSetupErrPanLast4: String
    val trustSetupTrusteeAddButton: String
    val trustSetupTrusteeCreateTitle: String
    val trustSetupTrusteeEditTitle: String
    val trustSetupTrusteeEmpty: String
    val trustSetupTrusteeInactiveChip: String
    val trustSetupTrusteeDeleteTitle: String
    val trustSetupTrusteeDeleteMessage: String
    val trustSetupTrusteeNameGu: String
    val trustSetupTrusteeNameEn: String
    val trustSetupTrusteeRoleKey: String
    val trustSetupTrusteeRoleLabelGu: String
    val trustSetupTrusteeRoleLabelEn: String
    val trustSetupTrusteeTermStart: String
    val trustSetupTrusteeTermEnd: String
    val trustSetupTrusteePhonePublic: String
    val trustSetupTrusteeSortOrder: String
    val trustSetupTrusteeIsActive: String
    val trustSetupTrusteePhotoLabel: String
    val trustSetupTrusteePhotoUploaded: String
    val trustSetupRolePresident: String
    val trustSetupRoleVicePresident: String
    val trustSetupRoleSecretary: String
    val trustSetupRoleJointSecretary: String
    val trustSetupRoleTreasurer: String
    val trustSetupRoleTrustee: String
    val trustSetupRoleOther: String
    val trustSetupErrNameGuEnRequired: String
    val trustSetupErrInvalidIndianPhone: String
    val trustSetupReportAddButton: String
    val trustSetupReportCreateTitle: String
    val trustSetupReportEmpty: String
    val trustSetupReportPublishedChip: String
    val trustSetupReportHiddenChip: String
    val trustSetupReportPublishButton: String
    val trustSetupReportUnpublishButton: String
    val trustSetupReportOpenFileButton: String
    val trustSetupReportTitleGu: String
    val trustSetupReportTitleEn: String
    val trustSetupReportFyLabel: String
    val trustSetupReportTypeLabel: String
    val trustSetupReportFileLabel: String
    val trustSetupReportTypeAudit: String
    val trustSetupReportTypeAgm: String
    val trustSetupReportTypeCert: String
    val trustSetupReportTypeOther: String
    val trustSetupErrTitleGuEnRequired: String
    val trustSetupErrInvalidFy: String
    val trustSetupErrReportFileRequired: String
    val trustSetupEduFundNotSetUp: String
    val trustSetupEduPaymentTitle: String
    val trustSetupEduUpiId: String
    val trustSetupEduUpiPayee: String
    val trustSetupEduBankName: String
    val trustSetupEduAccountName: String
    val trustSetupEduAccountNo: String
    val trustSetupEduIfsc: String
    val trustSetupEduInstructionsGu: String
    val trustSetupEduInstructionsEn: String
    val trustSetupEduQrLabel: String
    val trustSetupEduQrUploaded: String
    val trustSetupEduBasicsTitle: String
    val trustSetupEduAnnualTarget: String
    val trustSetupEduDescGu: String
    val trustSetupEduDescEn: String
    val trustSetupEduImpactTitle: String
    val trustSetupEduStudentsOutsideLabel: String
    val trustSetupErrInvalidIfsc: String
    val trustSetupErrInvalidUpi: String
    val trustSetupErrInvalidAmount: String
    val trustSetupErrInvalidWholeNumber: String
    val trustSetupAidOpenSwitch: String
    val trustSetupAidMaxAmountLabel: String
    val trustSetupAidGuidelinesGu: String
    val trustSetupAidGuidelinesEn: String
    val trustSetupErrMaxAmountMin1: String
    val trustSetupOfficersNote: String
    val trustSetupOfficersEmpty: String
    val trustSetupOfficerCanRecord: String
    val trustSetupOfficerCanApprove: String
    val trustSetupOfficerPrivateData: String
    val trustSetupOfficerRemoveAll: String
    val trustSetupOfficerRemoveTitle: String
    val trustSetupOfficerRemoveMessage: String
    val trustSetupOfficerSearchTitle: String
    val trustSetupOfficerSearchPlaceholder: String
    val trustSetupOfficerSearchHint: String
    val trustSetupOfficerSearchEmpty: String
    val trustSetupOfficerRoleTreasurer: String
    val trustSetupOfficerRoleApprover: String
    // Phase 18 Part B: Donation Receipts
    val trustReceiptButton: String
    val trustReceiptTitle: String
    val trustReceiptNoLabel: String
    val trustReceiptDonorNameLabel: String
    val trustReceiptDonorPanLabel: String
    val trustReceiptFundNameLabel: String
    val trustReceiptAmountLabel: String
    val trustReceiptPaidOnLabel: String
    val trustReceiptUtrLabel: String
    val trustReceipt80gFormat: String
    val trustReceiptFooter: String
    val trustReceiptSharePdfButton: String
    val trustReceiptGeneratingPdf: String
    // PWA v1.6.9 Parity — Prompt 1: My Businesses, Taxonomy Form & Business Media Uploads
    val commonCancel: String
    val commonClose: String
    val photoUploading: String
    val photoErrSignInRequired: String
    val myBusinessesTitle: String
    val myBusinessesSubtitle: String
    val myBusinessesAddButton: String
    val myBusinessesRefreshCd: String
    val myBusinessesEmpty: String
    val myBusinessesStatusPending: String
    val myBusinessesStatusLive: String
    val myBusinessesStatusRejected: String
    val myBusinessesStatusArchived: String
    val myBusinessesEditAwaitingPill: String
    val myBusinessesRejectionReasonLabel: String
    val myBusinessesNewMediaCaption: String
    val myBusinessesEditButton: String
    val myBusinessesHistoryButton: String
    val myBusinessesHistoryEmpty: String
    val myBusinessesDeleteButton: String
    val myBusinessesDeleteTitle: String
    fun myBusinessesDeleteMessage(name: String): String
    val myBusinessesEditSubmittedBanner: String
    val businessFormActivitiesLabel: String
    val businessErrActivitiesRequired: String
    val businessFormExistingSuffix: String
    val businessFormSubCategoryOther: String
    val businessFormSubCategoryOtherHint: String
    val businessFormWorkLocationLabel: String
    val businessFormLogoLabel: String
    val businessFormChooseLogo: String
    val businessFormRemoveMedia: String
    val businessFormPhotosLabel: String
    val businessFormAddPhotos: String
    val businessErrMaxPhotos: String

    // Member own profile photo & Account profile (Prompt 2 Part 1)
    val accountProfilePhotoButton: String
    val accountProfilePhotoHint: String
    val accountNoLinkedPerson: String
    val accountCorrectionRequestNote: String
    val accountRemovePhotoTitle: String
    val accountRemovePhotoMessage: String
    val accountFieldPersonId: String
    val accountFieldName: String
    val accountFieldFatherName: String
    val accountFieldSubCaste: String
    val accountFieldFamilyId: String
    val accountFieldMobiles: String
    val accountFieldAddress: String
    val accountFieldArea: String
    val accountFieldCityVillage: String
    val accountFieldLoginId: String

    // Event, Trust & Synnera image uploads (Prompt 2 Part 2)
    val eventFormChooseCoverImage: String
    val trustSetupUploadImageButton: String
    val synneraUploadImageButton: String
    val synneraPasteImageUrlHint: String

    // Business moderation parity, City moderators & Save bookmark (Prompt 3)
    val adminBusinessOwnerChangesBanner: String
    val adminBusinessApproveOwnerChanges: String
    val adminBusinessApproveOwnerEditDialogTitle: String
    val adminBusinessApproveOwnerEditDialogMessage: String
    val adminBusinessOwnerChangesApproved: String
    val adminBusinessRejectOwnerChanges: String
    val adminBusinessRejectOwnerEditDialogTitle: String
    val adminBusinessRejectOwnerEditDialogMessage: String
    val adminBusinessOwnerChangesRejected: String
    val adminBusinessChangedFieldsTitle: String
    val adminBusinessMediaRemoved: String
    val adminTileCityModerators: String
    val adminTileCityModeratorsSubtitle: String
    val cityModeratorsTitle: String
    val cityModeratorsAddButton: String
    val cityModeratorsAddTitle: String
    val cityModeratorsEmpty: String
    val cityModeratorsPickSubAdminLabel: String
    val cityModeratorsSearchSubAdminHint: String
    val cityModeratorsNoSubAdmins: String
    val cityModeratorsCityLabel: String
    val cityModeratorsCityHint: String
    val cityModeratorsErrSubAdminRequired: String
    val cityModeratorsErrCityRequired: String
    val cityModeratorsSavedBanner: String
    val cityModeratorsDeleteTitle: String
    fun cityModeratorsDeleteMessage(name: String, city: String): String
    val cityModeratorsDeleteButton: String
    val cityModeratorsDeletedBanner: String
    val businessDetailSaveCd: String
    val businessDetailUnsaveCd: String

    // Push notifications (FCM)
    val pushPermissionRationaleTitle: String
    val pushPermissionRationaleMessage: String
    val pushPermissionAllowButton: String
    val pushPermissionNotNowButton: String
    val pushSectionTitle: String
    val pushMasterToggleTitle: String
    val pushMasterToggleSubtitle: String
    val pushTypeEventReminder: String
    val pushTypeEventPublished: String
    val pushTypeEventUpdatedCritical: String
    val pushTypeEventInvitation: String
    val pushTypeEventCoOrganizer: String
    val pushCancelledAlwaysOnNote: String
    val errorLoginOriginNotAllowed: String
    // Step 1 V1.9.1 auth & password management
    val sessionEndedBannerMessage: String
    val sessionEndedSignInAction: String
    val dismissCd: String
    val errorLoginGeneric: String
    val memberForgotPasswordHint: String
    val forgotPasswordButton: String
    val forgotPasswordDialogTitle: String
    val forgotPasswordDialogSubtitle: String
    val forgotPasswordSendButton: String
    val forgotPasswordSendingLabel: String
    val forgotPasswordNeutralSuccess: String
    val setNewPasswordTitle: String
    val setNewPasswordSubtitle: String
    val currentPasswordLabel: String
    val newPasswordLabel: String
    val confirmNewPasswordLabel: String
    val passwordPolicyHint: String
    val setNewPasswordSubmit: String
    val setNewPasswordSaving: String
    val setNewPasswordSuccess: String
    val setNewPasswordErrorGeneric: String
    val errorPasswordLengthRange: String
    val errorPasswordMismatch: String
    val errorCurrentPasswordRequired: String
    val moreMenuChangePassword: String
    val moreMenuChangePasswordSubtitle: String
    val changePasswordTitle: String
    val changePasswordSubtitle: String
    val changePasswordSubmit: String
    val changePasswordSaving: String
    val changePasswordSuccess: String
    val changePasswordErrorGeneric: String
    val recoveryLinkInvalidError: String
    // Step 2 V1.10.2 navigation, share, deep links & image viewer
    val tabSynnera: String
    val tabDashboard: String
    val moreGroupCommunity: String
    val moreGroupMyTools: String
    val moreGroupPreferences: String
    val moreMenuEvents: String
    val moreMenuEventsSubtitle: String
    val moreMenuFamilyTree: String
    val moreMenuFamilyTreeSubtitle: String
    val moreMenuCorrections: String
    val moreMenuCorrectionsSubtitle: String
    val moreMenuSynneraAdmin: String
    val moreMenuSynneraAdminSubtitle: String
    val moreMenuSettings: String
    val moreMenuSettingsSubtitle: String
    val sharedLinkUnavailable: String
    val shareFromAppFooter: String
    val imageViewerCloseCd: String
    val imageViewerTitle: String
    // Step 3 Synnera native hub UI labels
    val synneraSectionAbout: String
    val synneraSectionProducts: String
    val synneraSectionEducation: String
    val synneraSectionDesigns: String
    val synneraSectionOffers: String
    val synneraSectionBrochures: String
    val synneraSectionContact: String
    val synneraProductAllProducts: String
    val synneraProductMoreOnWebsite: String
    val synneraProductFeaturesTitle: String
    val synneraEducationManufacturingFallback: String
    val synneraEducationCapabilitiesFallback: String

    // Step 4: Events family picker & digital invitation card
    val eventFamilyPickerSearchHint: String
    val eventFamilyPickerAllSubCastes: String
    val eventFamilyPickerAllVillages: String
    val eventFamilyPickerShowMore: String
    val eventFamilyPickerSelectedCountFormat: String
    val eventFamilyPickerDone: String
    val eventRsvpNoteCounterFormat: String
    val eventInvitationAction: String
    val eventInvitationTitle: String
    val eventInvitationLanguageLabel: String
    val eventInvitationTemplateLabel: String
    val eventInvitationSuggestedBadge: String
    val eventInvitationHostLabel: String
    val eventInvitationHostHint: String
    val eventInvitationGreetingLabel: String
    val eventInvitationHijriToggle: String
    val eventInvitationHijriLabel: String
    val eventInvitationShareButton: String
    val eventInvitationSaveButton: String
    val eventInvitationSavedFeedback: String
    val eventInvitationErrorFeedback: String
    val eventInvitationRenderingLabel: String
    val eventInvitationPreviewCd: String
    val eventInvitationNoUploadHint: String

    // Step 6A: Dashboard total_persons, Archive accounts lifecycle tab, Sub-Admin password management
    val adminStatTotalPersons: String
    val archiveTabMemberAccounts: String
    val archiveAccountsEmptyTitle: String
    val archiveAccountsEmptyMessage: String
    val archiveAccountsArchiveButton: String
    val archiveAccountsPickerTitle: String
    val archiveAccountsPickerSubtitle: String
    val archiveAccountsPickerEmpty: String
    val archiveAccountsKindMember: String
    val archiveAccountsKindSubAdmin: String
    val archiveAccountsSavedAssignmentsFormat: String
    val archiveAccountsActionArchive: String
    val archiveAccountsActionRemoveRole: String
    val archiveAccountsActionRestore: String
    val archiveAccountsActionPurge: String
    val archiveAccountsConfirmArchiveMemberTitle: String
    val archiveAccountsConfirmArchiveMemberMessage: String
    val archiveAccountsConfirmRemoveSubAdminTitle: String
    val archiveAccountsConfirmRemoveSubAdminMessage: String
    val archiveAccountsConfirmRestoreTitle: String
    val archiveAccountsConfirmRestoreMemberMessage: String
    val archiveAccountsConfirmRestoreSubAdminMessage: String
    val archiveAccountsConfirmPurgeTitle: String
    val archiveAccountsConfirmPurgeMemberMessage: String
    val archiveAccountsConfirmPurgeSubAdminMessage: String
    val archiveAccountsArchivedBanner: String
    val archiveAccountsRestoredBanner: String
    val archiveAccountsPurgedBanner: String
    val archiveAccountsServerCodeFormat: String
    val archiveAccountsSelfHint: String

    val moreMenuMemberPasswords: String
    val moreMenuMemberPasswordsSubtitle: String
    val subAdminPwdScreenTitle: String
    val subAdminPwdSearchHint: String
    val subAdminPwdEmptyTitle: String
    val subAdminPwdEmptyMessage: String
    val subAdminPwdResetAction: String
    val subAdminPwdDialogTitle: String
    val subAdminPwdModeManual: String
    val subAdminPwdModeGenerate: String
    val subAdminPwdGenerateHint: String
    val subAdminPwdMinLengthHint: String
    val subAdminPwdSubmitButton: String
    val subAdminPwdRevealTitle: String
    val subAdminPwdRevealWarning: String
    val subAdminPwdRevealSecureNote: String
    val subAdminPwdCopyButton: String
    val subAdminPwdCopiedMessage: String
    val subAdminPwdDoneButton: String
    val subAdminPwdResetSuccessBanner: String

    // Step 6B: Family -> Tree picker & CSV Bulk Import
    val familyTreePickerTitle: String
    val familyTreePickerSubtitle: String
    val familyTreeEmptyPeopleMessage: String
    val familyTreeMarkerHead: String
    val familyTreeMarkerDeceased: String
    val familyTreeLoadingPeople: String

    val adminTileBulkImport: String
    val adminTileBulkImportSubtitle: String
    val bulkImportScreenTitle: String
    val bulkImportPickCsvButton: String
    val bulkImportFormatNote: String
    val bulkImportColumnsHint: String
    val bulkImportSummaryFormat: String
    val bulkImportValidChipFormat: String
    val bulkImportInvalidChipFormat: String
    val bulkImportDuplicateWarningFormat: String
    val bulkImportRowNumberFormat: String
    val bulkImportConfirmDuplicatesLabel: String
    val bulkImportSubmitButtonFormat: String
    val bulkImportConfirmTitle: String
    val bulkImportConfirmMessageFormat: String
    val bulkImportConfirmAction: String
    val bulkImportResultTitle: String
    val bulkImportResultCreatedFormat: String
    val bulkImportResultSkippedFormat: String
    val bulkImportResultDuplicatesFormat: String
    val bulkImportResultFailedFormat: String
    val bulkImportEmptyFileError: String
    val bulkImportNoValidRowsError: String
    val bulkImportReadError: String
    val bulkImportResetButton: String
    val bulkImportErrMissingHeadName: String
    val bulkImportErrInvalidMapUrl: String
    val bulkImportErrInvalidMobile: String
    val bulkImportWarnPossibleDuplicate: String

    // Step 7: Community Rules reader & management
    val communityRulesTitle: String
    val communityRulesSubtitle: String
    val communityRulesMenuSubtitle: String
    val communityRulesMembersOnlyNotice: String
    val communityRulesLoginButton: String
    val communityRulesSearchHint: String
    val communityRulesEmptySearch: String
    val communityRulesEmptyContent: String
    val communityRulesClauseCountFormat: String
    val communityRulesCopyCd: String
    val communityRulesCopiedMessage: String
    val communityRulesShareCd: String
    val communityRulesDisclaimer: String
    val communityRulesLoading: String
    val communityRulesErrorTitle: String
    val communityRulesLangGujarati: String
    val communityRulesLangEnglish: String

    val adminTileCommunityRules: String
    val adminTileCommunityRulesSubtitle: String
    val rulesAdminTitle: String
    val rulesAdminTabContent: String
    val rulesAdminTabPermissions: String
    val rulesAdminTabHistory: String
    val rulesAdminVisibilityLabel: String
    val rulesAdminVisibilityEveryone: String
    val rulesAdminVisibilityMembers: String
    val rulesAdminVisibilitySaved: String
    val rulesAdminSectionsTitle: String
    val rulesAdminClausesTitle: String
    val rulesAdminAddSection: String
    val rulesAdminEditSection: String
    val rulesAdminAddClause: String
    val rulesAdminEditClause: String
    val rulesAdminArchiveAction: String
    val rulesAdminRestoreAction: String
    val rulesAdminStatusPublished: String
    val rulesAdminStatusArchived: String
    val rulesAdminNoSections: String
    val rulesAdminSelectSectionHint: String
    val rulesAdminNoClauses: String
    val rulesAdminTitleGuLabel: String
    val rulesAdminTitleEnLabel: String
    val rulesAdminContentGuLabel: String
    val rulesAdminContentEnLabel: String
    val rulesAdminSortOrderLabel: String
    val rulesAdminSaveButton: String
    val rulesAdminSectionSaved: String
    val rulesAdminClauseSaved: String
    val rulesAdminArchivedSuccess: String
    val rulesAdminRestoredSuccess: String
    val rulesAdminValidationTitlesRequired: String
    val rulesAdminValidationClauseFieldsRequired: String
    val rulesAdminValidationSortOrderInvalid: String
    val rulesAdminArchiveConfirmTitle: String
    val rulesAdminArchiveConfirmMessage: String
    val rulesAdminRestoreConfirmTitle: String
    val rulesAdminRestoreConfirmMessage: String
    val rulesAdminReadOnlyNote: String

    val rulesPermExplanationNote: String
    val rulesPermSelectSubAdminLabel: String
    val rulesPermNoSubAdmins: String
    val rulesPermAccess: String
    val rulesPermAddSections: String
    val rulesPermEditSections: String
    val rulesPermDeleteSections: String
    val rulesPermAddClauses: String
    val rulesPermEditClauses: String
    val rulesPermDeleteClauses: String
    val rulesPermReorder: String
    val rulesPermPublish: String
    val rulesPermViewHistory: String
    val rulesPermSaveButton: String
    val rulesPermRevokeButton: String
    val rulesPermRevokeConfirmTitle: String
    val rulesPermRevokeConfirmMessage: String
    val rulesPermSavedMessage: String
    val rulesPermRevokedMessage: String
    val rulesPermValidationAccessRequired: String

    val rulesHistoryRevisionsTitle: String
    val rulesHistoryAuditLogsTitle: String
    val rulesHistoryEmptyRevisions: String
    val rulesHistoryEmptyAuditLogs: String
    val rulesHistoryRestoreRevisionAction: String
    val rulesHistoryRestoreConfirmTitle: String
    val rulesHistoryRestoreConfirmMessage: String
    val rulesHistoryRevisionRestored: String
    val rulesHistoryChangedByFormat: String
    val rulesHistoryEntitySection: String
    val rulesHistoryEntityClause: String

    // Step 8: Community Group Chat
    val tabChat: String
    val chatScreenTitle: String
    val chatChannelAnnouncements: String
    val chatChannelGeneral: String
    val chatAnnouncementsReadOnlyNote: String
    val chatComposerHint: String
    val chatComposerHintEdit: String
    val chatSendCd: String
    val chatAttachImageCd: String
    val chatPickGallery: String
    val chatTakePhoto: String
    val chatRecordVoiceCd: String
    val chatStopRecordingCd: String
    val chatCancelRecordingCd: String
    val chatVoiceRecordingLabel: String
    val chatVoiceMaxReached: String
    val chatVoicePlayCd: String
    val chatVoicePauseCd: String
    val chatVoiceNoteLabel: String
    val chatImageMessageLabel: String
    val chatUrgentNoticeLabel: String
    val chatUrgentNoticeButton: String
    val chatPinnedStripTitle: String
    val chatLoadOlderAction: String
    val chatEmptyMessages: String
    val chatLoadingMessages: String
    val chatUploadingMedia: String
    val chatConnectionLost: String
    val chatReconnectAction: String
    val chatAdminBadge: String
    val chatEditedLabel: String
    val chatDeletedPlaceholder: String
    val chatReplyingToLabel: String
    val chatEditingLabel: String
    val chatCancelAction: String
    val chatSaveAction: String
    val chatCopyTextAction: String
    val chatCopiedToast: String
    val chatReplyAction: String
    val chatEditAction: String
    val chatDeleteAction: String
    val chatDeleteEveryoneAction: String
    val chatReportAction: String
    val chatPinAction: String
    val chatUnpinAction: String
    val chatMute24hAction: String
    val chatMute7dAction: String
    val chatUnmuteAction: String
    val chatMuteReasonHint: String
    val chatMuteConfirmTitle: String
    val chatMutedBannerFormat: String
    val chatSlowModeCountdownFormat: String
    val chatSlowModeLabel: String
    val chatSlowModeOff: String
    val chatSlowModeSecondsFormat: String
    val chatReportDialogTitle: String
    val chatReportReasonHint: String
    val chatReportSubmitAction: String
    val chatReportSubmittedToast: String
    val chatDeleteConfirmTitle: String
    val chatDeleteConfirmMessage: String
    val chatModerationTitle: String
    val chatModerationOpenCd: String
    val chatModerationTabReports: String
    val chatModerationTabMutes: String
    val chatModerationTabSlowMode: String
    val chatModerationNoReports: String
    val chatModerationNoMutes: String
    val chatModerationDismissAction: String
    val chatModerationReviewedAction: String
    val chatModerationDeleteMsgAction: String
    val chatModerationReportReasonPrefix: String
    val chatModerationMutedUntilFormat: String
    val chatNoticeCreateTitle: String
    val chatNoticeEditTitle: String
    val chatNoticeCorrectedBadge: String
    val chatNoticeResolvedBadge: String
    val chatNoticeExpiredBadge: String
    val chatNoticeResolveAction: String
    val chatNoticeEditAction: String
    val chatNoticeCallAction: String
    val chatNoticeOpenMapAction: String
    val chatNoticePublishAction: String
    val chatNoticeCatMayyat: String
    val chatNoticeCatZiyarat: String
    val chatNoticeCatMeeting: String
    val chatNoticeCatBlood: String
    val chatNoticeSubtypeZiyarat: String
    val chatNoticeSubtypeChehlum: String
    val chatNoticeDeceasedName: String
    val chatNoticeMarhumName: String
    val chatNoticeAge: String
    val chatNoticeFatherHusbandName: String
    val chatNoticeAreaVillage: String
    val chatNoticeJanazaTime: String
    val chatNoticeNamazPreset: String
    val chatNoticeNamazZohar: String
    val chatNoticeNamazAsar: String
    val chatNoticeNamazMaghrib: String
    val chatNoticeNamazCustom: String
    val chatNoticeKabrastan: String
    val chatNoticeHomeAddress: String
    val chatNoticeEventDate: String
    val chatNoticeTimeWindow: String
    val chatNoticeVenue: String
    val chatNoticeMeetingTitle: String
    val chatNoticeAgenda: String
    val chatNoticeTargetAudience: String
    val chatNoticeAudienceAll: String
    val chatNoticeAudienceKarobari: String
    val chatNoticeAudienceYouth: String
    val chatNoticeMeetingDate: String
    val chatNoticeMeetingTime: String
    val chatNoticePatientName: String
    val chatNoticeBloodGroup: String
    val chatNoticeHospitalName: String
    val chatNoticeHospitalCity: String
    val chatNoticeUnitsRequired: String
    val chatNoticeNoteGu: String
    val chatNoticeNoteEn: String
    val chatNoticeMapUrl: String
    val chatNoticeContactPhone: String
    val chatNoticeContactLabel: String
    val chatNoticeShowPhoneConsent: String
    val chatNoticeConsentHelper: String
    val chatMicRationaleTitle: String
    val chatMicRationaleMessage: String
    val chatMicPermissionDenied: String
    val chatErrActiveMemberRequired: String
    val chatErrAccountSuspended: String
    val chatErrMuted: String
    val chatErrSlowMode: String
    val chatErrEditWindowExpired: String
    val chatErrAdminOnly: String
    val chatErrOnlyOwnMessages: String
    val chatErrTextOnlyEdit: String
    val chatErrImageType: String
    val chatErrImageTooLarge: String
    val chatErrVoiceTooLarge: String
    val chatErrVoiceDuration: String
    val chatErrImageKitUnavailable: String
    val chatErrMessageTooLong: String
    val chatErrNoticeRequiredFields: String
    val chatErrGeneric: String
    val chatDefaultMemberName: String
    val chatMessageActionsTitle: String
    val chatDeleteOwnDone: String
    val chatActionSuccess: String
    val chatReactionPickerLabel: String
    val headerProfileCd: String
    val headerProfileMyProfile: String
    val headerProfileLoginCd: String
    val sessionReconnectingLabel: String
    val sessionReconnectingRetryButton: String
    val sessionReconnectingSignInAgainButton: String
    val loginAdminSwitchLink: String
    val loginBackToMemberLink: String
    val sessionEndedSignedOutElsewhereMessage: String
    val accountOpenByDefaultTitle: String
    val accountOpenByDefaultSubtitle: String

    fun roleLabel(role: UserRole): String = when (role) {
        UserRole.SUPER_ADMIN -> roleSuperAdmin
        UserRole.SUB_ADMIN -> roleSubAdmin
        UserRole.MEMBER -> roleMember
    }
}

object GujaratiStrings : AppStrings {
    override val appName = "અજમેરી સમાજ"
    override val appSubtitle = "Ajmeri Community"
    override val languageGujaratiShort = "ગુજરાતી"
    override val languageEnglishShort = "EN"
    override val languageSwitchCd = "ભાષા બદલો"
    // Auth
    override val loginTitle = "સ્વાગત છે"
    override val loginSubtitle = "આગળ વધવા માટે તમારા ખાતામાં લૉગિન કરો"
    override val loginModeMember = "સભ્ય"
    override val loginModeAdmin = "એડમિન"
    override val memberIdentifierLabel = "મોબાઇલ નંબર અથવા મેમ્બર આઈડી"
    override val memberIdentifierPlaceholder = "દા.ત. 9876543210 અથવા AJM-1042"
    override val adminEmailLabel = "ઇમેઇલ સરનામું"
    override val adminEmailPlaceholder = "admin@ajmericommunity.org"
    override val passwordLabel = "પાસવર્ડ"
    override val passwordPlaceholder = "તમારો પાસવર્ડ દાખલ કરો"
    override val showPasswordCd = "પાસવર્ડ બતાવો"
    override val hidePasswordCd = "પાસવર્ડ છુપાવો"
    override val signInButton = "લૉગિન કરો"
    override val signingInLabel = "લૉગિન થઈ રહ્યું છે..."
    override val checkingSessionLabel = "સત્ર તપાસાઈ રહ્યું છે..."
    override val signOutCd = "લૉગઆઉટ"
    override val configPlaceholderTitle = "Supabase સેટઅપ બાકી છે"
    override val configPlaceholderMessage = "સાચા SUPABASE_URL અને SUPABASE_ANON_KEY ને AI Studio Secrets અથવા SupabaseConfig.kt માં ઉમેરો."
    override val errorEmptyIdentifier = "કૃપા કરીને મોબાઇલ નંબર અથવા મેમ્બર આઈડી દાખલ કરો."
    override val errorEmptyEmail = "કૃપા કરીને ઇમેઇલ સરનામું દાખલ કરો."
    override val errorInvalidEmail = "કૃપા કરીને માન્ય ઇમેઇલ સરનામું દાખલ કરો."
    override val errorEmptyPassword = "કૃપા કરીને પાસવર્ડ દાખલ કરો."
    override val errorConfigMissing = "Supabase URL અને anon key હજી પ્લેસહોલ્ડર છે. કૃપા કરીને SupabaseConfig.kt અથવા Secrets માં સેટ કરો."
    override val errorProfileRoleMissing = "તમારી પ્રોફાઇલ અથવા રોલ profiles ટેબલમાંથી ચકાસી શકાયા નથી."
    override val errorLoginFailed = "લૉગિન નિષ્ફળ ગયું. કૃપા કરીને વિગતો તપાસીને ફરી પ્રયાસ કરો."
    // Roles
    override val roleSuperAdmin = "સુપર એડમિન"
    override val roleSubAdmin = "સબ એડમિન"
    override val roleMember = "સભ્ય"
    // Navigation tabs
    override val tabDirectory = "ડિરેક્ટરી"
    override val tabEvents = "કાર્યક્રમો"
    override val tabBusiness = "વ્યવસાય"
    override val tabMore = "વધુ"
    // Directory
    override val directoryTitle = "કુટુંબ ડિરેક્ટરી"
    override val directorySearchPlaceholder = "નામ, ગામ, વિસ્તાર અથવા વ્યવસાય શોધો..."
    override val directoryClearSearchCd = "શોધ સાફ કરો"
    override val directoryLoadMore = "વધુ લોડ કરો"
    override val directoryLoading = "કુટુંબો લોડ થઈ રહ્યા છે..."
    override val directoryEmptyTitle = "કોઈ કુટુંબ મળ્યું નથી"
    override val directoryEmptyMessage = "તમારી શોધ સાથે મેળ ખાતું કોઈ પરિણામ મળ્યું નથી."
    override val directoryErrorTitle = "ડિરેક્ટરી લોડ થઈ શકી નથી"
    override val directoryRetry = "ફરી પ્રયાસ કરો"
    override val fieldSubCaste = "અટક / પેટા-જ્ઞાતિ"
    override val fieldVillage = "ગામ"
    override val fieldArea = "વિસ્તાર"
    override val fieldOccupation = "વ્યવસાય"
    override val fieldMembersCount = "સભ્યો"
    // Directory Filters, Sort & View Mode
    override val filterButtonCd = "ફિલ્ટર"
    override val filterSheetTitle = "ફિલ્ટર કરો"
    override val filterAllOption = "બધા"
    override val filterSubCasteLabel = "અટક / પેટા-જ્ઞાતિ"
    override val filterVillageCityLabel = "ગામ / શહેર"
    override val filterAreaLabel = "વિસ્તાર"
    override val filterAreaPlaceholder = "વિસ્તાર દાખલ કરો"
    override val filterOccupationLabel = "વ્યવસાય"
    override val filterOccupationPlaceholder = "વ્યવસાય દાખલ કરો"
    override val filterApply = "લાગુ કરો"
    override val filterClear = "સાફ કરો"
    override val filterOptionsLoading = "વિકલ્પો લોડ થઈ રહ્યા છે..."
    override fun activeFiltersCountLabel(count: Int): String = "$count ફિલ્ટર"
    override val sortLabel = "ક્રમ"
    override val sortName = "નામ (A-Z)"
    override val sortRecent = "નવીનતમ"
    override val sortUpdated = "તાજેતરમાં અપડેટ"
    override val sortCity = "ગામ / શહેર"
    override val sortSubCaste = "પેટા-જ્ઞાતિ"
    override val viewModeCardsCd = "કાર્ડ વ્યૂ"
    override val viewModeListCd = "કોમ્પેક્ટ લિસ્ટ વ્યૂ"
    // Family Profile Screen
    override val profileScreenTitle = "કુટુંબ પ્રોફાઇલ"
    override val profileBackCd = "પાછા જાઓ"
    override val profileShareCd = "શેર કરો"
    override val profileShareLabel = "શેર કરો"
    override val profileLoading = "કુટુંબની વિગતો લોડ થઈ રહી છે..."
    override val profileErrorTitle = "વિગતો લોડ થઈ શકી નથી"
    override val profileFatherName = "પિતાનું નામ"
    override val profileSubCaste = "અટક / પેટા-જ્ઞાતિ"
    override val profileVillageCity = "ગામ / શહેર"
    override val profileArea = "વિસ્તાર"
    override val profileAddress = "સરનામું"
    override val profileMobileNumbers = "મોબાઇલ નંબર"
    override val profileCall = "કૉલ કરો"
    override val profileWhatsApp = "WhatsApp"
    override val profileOpenInMaps = "મેપ્સમાં ખોલો"
    override val profileFamilyCode = "ફેમિલી કોડ"
    // Directory Phase 3 — Persons & Person Profile
    override val segmentFamilies = "પરિવારો"
    override val segmentPersons = "વ્યક્તિઓ"
    override val personsLoading = "વ્યક્તિઓ લોડ થઈ રહ્યા છે..."
    override val personsEmptyTitle = "કોઈ વ્યક્તિ મળી નથી"
    override val personsEmptyMessage = "તમારી શોધ અથવા ફિલ્ટર સાથે મેળ ખાતી કોઈ વ્યક્તિ મળી નથી."
    override val personProfileTitle = "વ્યક્તિ પ્રોફાઇલ"
    override val personProfileNotAvailable = "પ્રોફાઇલ ઉપલબ્ધ નથી અથવા દૃશ્યમાન નથી"
    override val personDeceasedBadge = "સ્વર્ગસ્થ"
    override val personGender = "જાતિ"
    override val personDateOfBirth = "જન્મ તારીખ"
    override val personDateOfDeath = "અવસાન તારીખ"
    override val personBiography = "પરિચય"
    override val personRelativesSection = "સંબંધીઓ"
    override val personRelativesParents = "માતા-પિતા"
    override val personRelativesSpouse = "જીવનસાથી"
    override val personRelativesChildren = "સંતાનો"
    override val personFamiliesSection = "પરિવારો"
    override val personPrimaryFamilyBadge = "મુખ્ય"
    // Family Tree (Phase 4)
    override val familyTreeButton = "કુટુંબ વૃક્ષ"
    override val viewFamilyTreeButton = "કુટુંબ વૃક્ષ જુઓ"
    override val treeSearchTitle = "કુટુંબ વૃક્ષ શોધો"
    override val treeSearchPlaceholder = "વ્યક્તિનું નામ શોધો..."
    override val treeMyTreeButton = "મારું વૃક્ષ"
    override val treeMyTreeSubtitle = "તમારું લિંક કરેલ કુટુંબ વૃક્ષ સીધું ખોલો"
    override val treeSearchPromptTitle = "કુટુંબ વૃક્ષ શોધો"
    override val treeSearchPromptMessage = "કોઈપણ વ્યક્તિનું કુટુંબ વૃક્ષ જોવા માટે તેમનું નામ શોધો."
    override val treeSearchEmptyTitle = "કોઈ વ્યક્તિ મળી નથી"
    override val treeSearchEmptyMessage = "આ નામ સાથે કોઈ પરિણામ મળ્યું નથી. બીજું નામ અજમાવો."
    override val treeSearchLoading = "વ્યક્તિઓ શોધાઈ રહ્યા છે..."
    override val treeSearchErrorTitle = "શોધ નિષ્ફળ ગઈ"
    override val treeScreenTitle = "કુટુંબ વૃક્ષ"
    override val treeLoading = "કુટુંબ વૃક્ષ લોડ થઈ રહ્યું છે..."
    override val treeErrorTitle = "કુટુંબ વૃક્ષ લોડ થઈ શક્યું નથી"
    override val treeEmptyTitle = "કોઈ વૃક્ષ માહિતી નથી"
    override val treeEmptyMessage = "આ વ્યક્તિ માટે કુટુંબ વૃક્ષના સભ્યો ઉપલબ્ધ નથી."
    override val treeLimitWarning = "વૃક્ષની મર્યાદા પૂર્ણ થઈ છે. નાની શ્રેણી પસંદ કરો."
    override val treeRangeCloseFamily = "નજીકનો પરિવાર"
    override val treeRangeExtendedFamily = "વિસ્તૃત પરિવાર"
    override val treeRangeFullLineage = "સંપૂર્ણ વંશાવળી"
    override val treeViewModeLabel = "દૃશ્ય"
    override val treeViewModeFull = "સંપૂર્ણ"
    override val treeViewModeAncestors = "પૂર્વજો"
    override val treeViewModeDescendants = "વંશજો"
    override val treeGenUpFormat = "%d પેઢી ઉપર"
    override val treeGenGreatGrandparents = "પરદાદા-પરદાદી"
    override val treeGenGrandparents = "દાદા-દાદી"
    override val treeGenParents = "માતા-પિતા"
    override val treeGenSameGeneration = "આ પેઢી (ભાઈ-બહેન)"
    override val treeGenChildren = "સંતાન"
    override val treeGenGrandchildren = "પૌત્ર-પૌત્રી"
    override val treeGenDownFormat = "%d પેઢી નીચે"
    override val treeBadgeRoot = "મૂળ વ્યક્તિ"
    override val treeBadgeSpouse = "જીવનસાથી"
    override val treeActionOpenProfile = "પ્રોફાઇલ ખોલો"
    override val treeActionMakeRoot = "આમને મૂળ બનાવો"
    override val treeNoBiography = "પરિચય ઉપલબ્ધ નથી."
    // Family Tree visual views & exports (Phase 14B)
    override val treeViewTabTree = "વૃક્ષ"
    override val treeViewTabList = "યાદી"
    override val treeOrientationHorizontal = "આડું"
    override val treeOrientationVertical = "ઊભું"
    override val treeOrientationToggleCd = "દિશા બદલો"
    override val treeBadgeMe = "હું"
    override val treeControlZoomInCd = "ઝૂમ ઇન"
    override val treeControlZoomOutCd = "ઝૂમ આઉટ"
    override val treeControlFitCd = "સ્ક્રીન પર ફિટ કરો"
    override val treeControlCenterRootCd = "મૂળ વ્યક્તિ પર કેન્દ્રિત કરો"
    override val treeControlGoToMe = "મારી પાસે જાઓ"
    override val treeControlFullScreenCd = "પૂર્ણ સ્ક્રીન"
    override val treeControlExitFullScreenCd = "પૂર્ણ સ્ક્રીન બંધ કરો"
    override val treeSheetFocusHere = "અહીં વૃક્ષ કેન્દ્રિત કરો"
    override val treeSheetViewProfile = "પ્રોફાઇલ જુઓ"
    override val treeSheetTapRelativeHint = "વૃક્ષમાં જવા માટે સંબંધી પર ટેપ કરો"
    override val treeExportMenuCd = "એક્સપોર્ટ વિકલ્પો"
    override val treeExportPdf = "PDF તરીકે શેર કરો"
    override val treeExportCsv = "સ્પ્રેડશીટ (CSV) તરીકે શેર કરો"
    override val treeExportCommunity = "સમગ્ર સમાજ એક્સપોર્ટ કરો"
    override val treeExportWorkingPdf = "PDF તૈયાર થઈ રહ્યું છે..."
    override val treeExportWorkingCsv = "CSV ફાઇલ તૈયાર થઈ રહી છે..."
    override val treeExportCommunityProgressFormat = "સમગ્ર સમાજ વૃક્ષ એક્સપોર્ટ થઈ રહ્યું છે... %d રેકોર્ડ લોડ થયા"
    override val treeExportPdfTitleFormat = "કુટુંબ વૃક્ષ - %s"
    override val treeExportPdfFooter = "માત્ર તમને દૃશ્યમાન વિગતો અને મંજૂર થયેલા સંબંધો જ દર્શાવવામાં આવ્યા છે."
    override val treeExportFailed = "એક્સપોર્ટ નિષ્ફળ ગયું."
    override val treeExportEmptyCommunity = "એક્સપોર્ટ માટે કોઈ ડેટા મળ્યો નથી."
    override val treeExportShareChooser = "કુટુંબ વૃક્ષ શેર કરો"
    // Events (Phase 5)
    override val eventsTitle = "કાર્યક્રમો"
    override val eventsSearchPlaceholder = "કાર્યક્રમ, સ્થળ અથવા વિગત શોધો..."
    override val eventsFilterMyFamily = "મારું કુટુંબ"
    override val eventsFilterCommunity = "સમાજ"
    override val eventsFilterInvited = "આમંત્રણ"
    override val eventsFilterCalendar = "કૅલેન્ડર"
    override val eventsCategoryLabel = "શ્રેણી"
    override val eventsCategoryAll = "બધા"
    override val eventsCategoryWedding = "લગ્ન"
    override val eventsCategoryEngagement = "સગાઈ"
    override val eventsCategoryBirth = "જન્મ પ્રસંગ"
    override val eventsCategoryDeathAnnouncement = "શોક સમાચાર"
    override val eventsCategoryBesanu = "ફાતેહા / મજલિસ"
    override val eventsCategoryReligious = "ધાર્મિક પ્રસંગ"
    override val eventsCategoryOther = "અન્ય પ્રસંગ"
    override val eventsStatusCancelled = "રદ"
    override val eventsLoading = "કાર્યક્રમો લોડ થઈ રહ્યા છે..."
    override val eventsEmptyTitle = "કોઈ કાર્યક્રમ નથી"
    override val eventsEmptyMessage = "આ ફિલ્ટર અથવા શોધ માટે કોઈ કાર્યક્રમ મળ્યો નથી."
    override val eventsErrorTitle = "કાર્યક્રમો લોડ થઈ શક્યા નથી"
    override val eventsCalendarPrevMonthCd = "પાછલો મહિનો"
    override val eventsCalendarNextMonthCd = "આગલો મહિનો"
    override val eventsCalendarNoEventsOnDay = "આ તારીખે કોઈ કાર્યક્રમ નથી."
    override val eventDetailTitle = "કાર્યક્રમ વિગત"
    override val eventDetailLoading = "કાર્યક્રમની વિગતો લોડ થઈ રહી છે..."
    override val eventDetailErrorTitle = "કાર્યક્રમ લોડ થઈ શક્યો નથી"
    override val eventDetailNotFound = "કાર્યક્રમ ઉપલબ્ધ નથી."
    override val eventDetailDateTime = "તારીખ અને સમય"
    override val eventDetailVenue = "સ્થળ"
    override val eventDetailAddress = "સરનામું"
    override val eventDetailDescription = "વિગત"
    override val eventActionAddToCalendar = "કૅલેન્ડરમાં ઉમેરો"
    override val eventActionOpenInMaps = "મેપ્સમાં ખોલો"
    override val eventActionShare = "શેર કરો"
    override val eventRsvpSectionTitle = "હાજરી નોંધાવો (RSVP)"
    override val eventRsvpLoading = "RSVP વિગતો લોડ થઈ રહી છે..."
    override val eventRsvpGoing = "આવીશ"
    override val eventRsvpMaybe = "કદાચ"
    override val eventRsvpDeclined = "નહીં આવું"
    override val eventRsvpGuestsLabel = "મહેમાનોની સંખ્યા"
    override val eventRsvpGuestsDecreaseCd = "મહેમાનો ઘટાડો"
    override val eventRsvpGuestsIncreaseCd = "મહેમાનો વધારો"
    override val eventRsvpNoteLabel = "નોંધ (વૈકલ્પિક)"
    override val eventRsvpNotePlaceholder = "કોઈ સંદેશ અથવા નોંધ લખો..."
    override val eventRsvpSaveButton = "જવાબ સાચવો"
    override val eventRsvpSavingLabel = "સાચવાઈ રહ્યું છે..."
    override val eventRsvpClearButton = "મારો જવાબ કાઢો"
    override val eventRsvpSavedFeedback = "તમારો જવાબ સાચવવામાં આવ્યો છે."
    override val eventRsvpClearedFeedback = "તમારો જવાબ કાઢી નાખવામાં આવ્યો છે."
    override val eventRsvpSummaryTitle = "હાજરી સારાંશ"
    override val eventRsvpGuestsTotalFormat = "+%d મહેમાનો"
    override val eventRsvpResponsesTitle = "જવાબ આપનાર સભ્યો"
    // Business (Phase 6)
    override val businessTitle = "વ્યવસાય ડિરેક્ટરી"
    override val businessSearchPlaceholder = "વ્યવસાય, સેવા, વિસ્તાર અથવા શહેર શોધો..."
    override val businessChipEmergency = "ઇમરજન્સી 24x7"
    override val businessChipVerified = "ચકાસાયેલ"
    override val businessChipHomeBased = "ઘર-આધારિત"
    override val businessBadgeVerified = "ચકાસાયેલ"
    override val businessBadge24x7 = "24x7"
    override val businessBadgeHomeBased = "ઘર-આધારિત"
    override val businessBadgeDelivery = "ડિલિવરી ઉપલબ્ધ"
    override val businessBadgeOnline = "ઓનલાઈન સેવા"
    override val businessSortRecommended = "ભલામણ કરેલ"
    override val businessSortNewest = "નવીનતમ"
    override val businessSortContacted = "સૌથી વધુ સંપર્ક"
    override val businessFilterCategoryLabel = "શ્રેણી"
    override val businessFilterListingTypeLabel = "લિસ્ટિંગ પ્રકાર"
    override val businessFilterServiceModeLabel = "સેવા મોડ"
    override val businessFilterCityLabel = "શહેર"
    override val businessFilterCityPlaceholder = "શહેર દાખલ કરો"
    override val businessFilterPincodeLabel = "પિનકોડ"
    override val businessFilterPincodePlaceholder = "દા.ત. 363641"
    override val businessCatMedical = "મેડિકલ"
    override val businessCatGrocery = "કરિયાણું"
    override val businessCatClothing = "કપડાં"
    override val businessCatTuition = "ટ્યુશન"
    override val businessCatBeauty = "બ્યુટી"
    override val businessCatHomeRepair = "ઘર રિપેર"
    override val businessCatFood = "ફૂડ / ભોજન"
    override val businessCatRealEstate = "રિયલ એસ્ટેટ"
    override val businessCatTransport = "ટ્રાન્સપોર્ટ"
    override val businessCatProfessional = "પ્રોફેશનલ"
    override val businessCatOther = "અન્ય"
    override val businessTypeShop = "દુકાન"
    override val businessTypeService = "સેવા"
    override val businessTypeProfession = "વ્યવસાય / પ્રોફેશન"
    override val businessTypeFreelancer = "ફ્રીલાન્સર"
    override val businessTypeStartup = "સ્ટાર્ટઅપ"
    override val businessModeOffline = "ઓફલાઈન"
    override val businessModeOnline = "ઓનલાઈન"
    override val businessModeBoth = "બંને"
    override val businessLoading = "વ્યવસાયો લોડ થઈ રહ્યા છે..."
    override val businessEmptyTitle = "કોઈ વ્યવસાય મળ્યો નથી"
    override val businessEmptyMessage = "તમારી શોધ અથવા ફિલ્ટર સાથે મેળ ખાતો કોઈ વ્યવસાય મળ્યો નથી."
    override val businessErrorTitle = "વ્યવસાયો લોડ થઈ શક્યા નથી"
    override val businessDetailTitle = "વ્યવસાય વિગત"
    override val businessDetailLoading = "વ્યવસાયની વિગતો લોડ થઈ રહી છે..."
    override val businessDetailErrorTitle = "વિગતો લોડ થઈ શકી નથી"
    override val businessDetailNotAvailable = "વ્યવસાય માહિતી ઉપલબ્ધ નથી"
    override val businessDetailPhotosTitle = "ફોટા"
    override val businessDetailDescription = "વિગત"
    override val businessDetailCategory = "શ્રેણી"
    override val businessDetailListingType = "લિસ્ટિંગ પ્રકાર"
    override val businessDetailWorkingHours = "કામકાજનો સમય"
    override val businessDetailYearEstablished = "સ્થાપના વર્ષ"
    override val businessDetailPincode = "પિનકોડ"
    override val businessDetailPhone = "ફોન નંબર"
    override val businessDetailEmail = "ઇમેઇલ"
    override val businessDetailWebsite = "વેબસાઇટ"
    override val businessActionRecommend = "ભલામણ કરો"
    override val businessActionRecommended = "ભલામણ કરેલ"
    override val businessMoreOptionsCd = "વધુ વિકલ્પો"
    override val businessReportMenuItem = "લિસ્ટિંગ રિપોર્ટ કરો"
    override val businessReportDialogTitle = "લિસ્ટિંગ રિપોર્ટ કરો"
    override val businessReportReasonLabel = "કારણ"
    override val businessReportReasonPlaceholder = "કૃપા કરીને રિપોર્ટ કરવાનું કારણ લખો (ઓછામાં ઓછા 10 અક્ષરો)..."
    override val businessReportMinCharsError = "કૃપા કરીને ઓછામાં ઓછા 10 અક્ષરો દાખલ કરો."
    override val businessReportSubmit = "મોકલો"
    override val businessReportCancel = "રદ કરો"
    override val businessReportThankYou = "તમારા રિપોર્ટ બદલ આભાર. અમારી ટીમ તેની સમીક્ષા કરશે."
    // More Tab, Account, Notifications & Trust (Phase 7)
    override val moreTitle = "વધુ"
    override val moreMenuNotifications = "સૂચનાઓ"
    override val moreMenuNotificationsSubtitle = "છેલ્લા 30 દિવસની સમાજ સૂચનાઓ"
    override val moreMenuTrust = "ટ્રસ્ટ"
    override val moreMenuTrustSubtitle = "ઝાંખી, ખાતાવહી, ટ્રસ્ટીઓ અને અહેવાલો"
    override val moreMenuAccount = "ખાતું"
    override val moreMenuAccountSubtitle = "પ્રોફાઇલ વિગતો અને એપ સંસ્કરણ"
    override val moreMenuLanguage = "ભાષા"
    override val moreMenuLanguageSubtitle = "ગુજરાતી અથવા English પસંદ કરો"
    override val moreMenuTheme = "થીમ"
    override val themeDialogTitle = "થીમ પસંદ કરો"
    override val themeSystemDefault = "સિસ્ટમ પ્રમાણે"
    override val themeLight = "લાઇટ"
    override val themeDark = "ડાર્ક"
    override val loginToggleThemeToLightCd = "લાઇટ થીમ પર બદલો"
    override val loginToggleThemeToDarkCd = "ડાર્ક થીમ પર બદલો"
    override val moreMenuLogout = "લૉગઆઉટ"
    override val moreMenuLogoutSubtitle = "તમારા ખાતામાંથી સાઇન આઉટ કરો"
    override val logoutConfirmTitle = "લૉગઆઉટ કરવું છે?"
    override val logoutConfirmMessage = "શું તમે ખરેખર તમારા ખાતામાંથી લૉગઆઉટ કરવા માંગો છો?"
    override val logoutConfirmAction = "લૉગઆઉટ"
    // Account Screen
    override val accountTitle = "ખાતું"
    override val accountFullName = "પૂરું નામ"
    override val accountEmail = "ઇમેઇલ"
    override val accountMobile = "મોબાઇલ નંબર"
    override val accountMemberId = "મેમ્બર આઈડી"
    override val accountRole = "ભૂમિકા (રોલ)"
    override val accountAppVersion = "એપ સંસ્કરણ"
    override val accountDeleteTitle = "મારું ખાતું કાઢી નાખો"
    override val accountDeleteSubtitle = "ખાતું કાઢી નાખવા માટે સમાજના એડમિનનો સંપર્ક કરો"
    override val accountDeleteDialogTitle = "ખાતું કાઢી નાખવાની વિનંતી"
    override val accountDeleteDialogMessage = "તમારું ખાતું કાઢી નાખવા અથવા ડેટા દૂર કરવા માટે કૃપા કરીને સમાજના એડમિનનો સંપર્ક કરો. આ એપમાંથી સીધું ખાતું કાઢી શકાતું નથી."
    override val accountDialogOk = "સમજાયું"
    // Notifications Screen
    override val notificationsTitle = "સૂચનાઓ"
    override val notificationsMarkAllRead = "બધા વાંચેલા કરો"
    override val notificationsLoading = "સૂચનાઓ લોડ થઈ રહી છે..."
    override val notificationsErrorTitle = "સૂચનાઓ લોડ થઈ શકી નથી"
    override val notificationsEmptyTitle = "કોઈ સૂચના નથી"
    override val notificationsEmptyMessage = "છેલ્લા 30 દિવસમાં કોઈ નવી સૂચના મળી નથી."
    override val notificationsJustNow = "હમણાં જ"
    override val notificationsMinutesAgoFormat = "%d મિનિટ પહેલાં"
    override val notificationsHoursAgoFormat = "%d કલાક પહેલાં"
    override val notificationsDaysAgoFormat = "%d દિવસ પહેલાં"
    override val notificationsOpenEventHint = "કાર્યક્રમ જોવા માટે ટેપ કરો"
    override val notificationsOpenTrustHint = "ટ્રસ્ટ જોવા માટે ટેપ કરો"
    // Trust Screen
    override val trustTitle = "ટ્રસ્ટ"
    override val trustTabOverview = "ઝાંખી"
    override val trustTabLedger = "ખાતાવહી"
    override val trustTabTrustees = "ટ્રસ્ટીઓ"
    override val trustTabReports = "અહેવાલો"
    override val trustLoading = "ટ્રસ્ટ માહિતી લોડ થઈ રહી છે..."
    override val trustErrorTitle = "ટ્રસ્ટ માહિતી લોડ થઈ શકી નથી"
    override val trustEmptyTitle = "કોઈ માહિતી ઉપલબ્ધ નથી"
    override val trustEmptyMessage = "હાલમાં આ વિભાગમાં કોઈ રેકોર્ડ ઉપલબ્ધ નથી."
    override val trustProfileSectionTitle = "ટ્રસ્ટની વિગતો"
    override val trustRegistrationNo = "નોંધણી નંબર"
    override val trustRegistrationDate = "નોંધણી તારીખ"
    override val trustAddress = "સરનામું"
    override val trustReg12aNo = "12A નોંધણી નંબર"
    override val trustReg80gNo = "80G નોંધણી નંબર"
    override val trustReg80gValidUntil = "80G માન્યતા તારીખ"
    override val trustFundsSectionTitle = "ફંડ સારાંશ"
    override val trustBalanceLabel = "હાલનું બેલેન્સ"
    override val trustBalanceAsOfFormat = "%s સુધી"
    override val trustFyCreditsLabel = "આ નાણાકીય વર્ષની આવક"
    override val trustFyDebitsLabel = "આ નાણાકીય વર્ષનો ખર્ચ"
    override val trustAnnualTargetLabel = "વાર્ષિક લક્ષ્ય"
    override val trustLedgerFundLabel = "ફંડ"
    override val trustLedgerDirectionLabel = "પ્રકાર"
    override val trustLedgerDirectionAll = "બધા"
    override val trustLedgerDirectionCredit = "જમા (Credit)"
    override val trustLedgerDirectionDebit = "ઉધાર (Debit)"
    override val trustLedgerFyLabel = "નાણાકીય વર્ષ"
    override val trustLedgerCategoryLabel = "શ્રેણી"
    override val trustLedgerMonthLabel = "મહિનો"
    override val trustLedgerReversalBadge = "રિવર્સલ"
    override val trustLedgerVoucherFormat = "વાઉચર #%s"
    override val trustLedgerEmptyTitle = "કોઈ ખાતાવહી નોંધ નથી"
    override val trustLedgerEmptyMessage = "પસંદ કરેલા ફિલ્ટર માટે કોઈ વ્યવહાર મળ્યો નથી."
    override val trustTrusteesEmptyTitle = "કોઈ ટ્રસ્ટી માહિતી નથી"
    override val trustTrusteesEmptyMessage = "હાલમાં કોઈ સક્રિય ટ્રસ્ટી સૂચિબદ્ધ નથી."
    override val trustTrusteeTermLabel = "કાર્યકાળ"
    override val trustTrusteePresent = "ચાલુ"
    override val trustReportsEmptyTitle = "કોઈ અહેવાલ નથી"
    override val trustReportsEmptyMessage = "હાલમાં કોઈ પ્રકાશિત અહેવાલ ઉપલબ્ધ નથી."
    override val trustReportsFinancialYearFormat = "નાણાકીય વર્ષ %s"
    override val trustReportsOpening = "દસ્તાવેજ ખોલાઈ રહ્યો છે..."
    override val trustProfileNotSetUp = "ટ્રસ્ટ પ્રોફાઇલ હજી સેટ કરવામાં આવી નથી"
    override val trustFundsEmpty = "હજી કોઈ ફંડ નથી"
    override val copyErrorButton = "ભૂલ કૉપિ કરો"
    override val errorCopiedFeedback = "કૉપિ થઈ ગયું"
    // Phase 8: Trust Donate & Student Aid
    override val trustTabDonate = "દાન"
    override val trustTabStudentAid = "વિદ્યાર્થી સહાય"
    override val trustDonateFundTitle = "શિક્ષણ ફંડ"
    override val trustDonateNotSetUp = "શિક્ષણ ફંડ હજી સેટ કરવામાં આવ્યું નથી"
    override val trustDonateRaisedLabel = "એકત્રિત રકમ"
    override val trustDonateDisbursedLabel = "વિદ્યાર્થી સહાય વિતરણ"
    override val trustDonateStudentsLabel = "મદદ પામેલ વિદ્યાર્થીઓ"
    override val trustDonateDonorsLabel = "દાતાઓ"
    override val trustDonateHowToPayTitle = "દાન કેવી રીતે મોકલવું"
    override val trustDonatePayWithUpi = "UPI એપથી ચૂકવણી કરો"
    override val trustDonateNoUpiApp = "આ ફોનમાં કોઈ UPI એપ મળી નથી. કૃપા કરીને નીચેથી UPI ID અથવા બેંક વિગતો કૉપિ કરો."
    override val trustDonateUpiIdLabel = "UPI ID"
    override val trustDonateBankNameLabel = "બેંકનું નામ"
    override val trustDonateAccountNameLabel = "ખાતાધારકનું નામ"
    override val trustDonateAccountNoLabel = "ખાતા નંબર"
    override val trustDonateIfscLabel = "IFSC કોડ"
    override val trustDonateQrCaption = "ચૂકવણી માટે QR કોડ સ્કેન કરો"
    override val trustDonateCopyAction = "કૉપિ"
    override val trustDonateIHavePaidTitle = "મેં દાન મોકલી દીધું છે"
    override val trustDonateAmountLabel = "રકમ (₹)"
    override val trustDonateDatePaidLabel = "ચૂકવણીની તારીખ"
    override val trustDonateUtrLabel = "UTR / ટ્રાન્ઝેક્શન રેફરન્સ"
    override val trustDonateUtrHint = "8 થી 24 અક્ષરો અથવા અંકો"
    override val trustDonatePanLabel = "PAN (વૈકલ્પિક)"
    override val trustDonatePanHint = "દા.ત. ABCDE1234F"
    override val trustDonateShowNameLabel = "દાતા યાદીમાં મારું નામ બતાવો"
    override val trustDonateShowAmountLabel = "મારી રકમ પણ બતાવો"
    override val trustDonateSubmitButton = "દાન વિગત સબમિટ કરો"
    override val trustDonateSubmitting = "સબમિટ થઈ રહ્યું છે..."
    override val trustDonateSuccessMessage = "આભાર. ટ્રસ્ટના અધિકારીઓ દ્વારા તમારા દાનની પુષ્ટિ કરવામાં આવશે."
    override val trustDonateErrAmount = "કૃપા કરીને ઓછામાં ઓછી ₹1 રકમ દાખલ કરો."
    override val trustDonateErrDate = "ચૂકવણીની તારીખ ભવિષ્યની ન હોઈ શકે."
    override val trustDonateErrUtr = "UTR 8 થી 24 અક્ષરો અથવા અંકોનો હોવો જોઈએ."
    override val trustDonateErrPan = "માન્ય PAN દાખલ કરો (દા.ત. ABCDE1234F)."
    override val trustDonateMyDonationsTitle = "મારા દાન"
    override val trustDonateMyDonationsEmpty = "તમારા કોઈ દાન હજી નોંધાયેલા નથી."
    override val trustDonateStatusSubmitted = "બાકી (Pending)"
    override val trustDonateStatusConfirmed = "પુષ્ટિ થઈ (Confirmed)"
    override val trustDonateStatusRejected = "નામંજૂર (Rejected)"
    override val trustDonateStatusWithdrawn = "પાછું ખેંચેલ (Withdrawn)"
    override val trustDonateReceiptFormat = "રસીદ નં.: %s"
    override val trustDonateRejectReasonFormat = "કારણ: %s"
    override val trustDonateWithdrawButton = "પાછું ખેંચો"
    override val trustDonateWithdrawConfirmTitle = "દાન નોંધ પાછી ખેંચવી?"
    override val trustDonateWithdrawConfirmMessage = "શું તમે ખરેખર આ દાન નોંધ પાછી ખેંચવા માંગો છો?"
    override val trustDonateDonorWallTitle = "દાતા યાદી"
    override val trustDonateDonorWallEmpty = "હજી કોઈ દાતા નોંધાયેલા નથી."
    override val trustAidGuidelinesTitle = "વિદ્યાર્થી સહાય માર્ગદર્શિકા"
    override val trustAidNotConfigured = "વિદ્યાર્થી સહાય સેટિંગ્સ હજી ઉપલબ્ધ નથી."
    override val trustAidClosedBanner = "હાલમાં અરજીઓ બંધ છે"
    override val trustAidSummaryTitle = "વિદ્યાર્થી સહાય સારાંશ"
    override val trustAidAppsReceivedLabel = "મળેલી અરજીઓ"
    override val trustAidStudentsHelpedLabel = "મદદ પામેલ વિદ્યાર્થીઓ"
    override val trustAidTotalDisbursedLabel = "કુલ સહાય વિતરણ"
    override val trustAidSummaryEmpty = "હજી કોઈ સારાંશ ઉપલબ્ધ નથી."
    override val trustAidMyAppsTitle = "મારી અરજીઓ"
    override val trustAidMyAppsEmpty = "તમે હજી કોઈ વિદ્યાર્થી સહાય અરજી કરી નથી."
    override val trustAidRequestedLabel = "માંગેલી રકમ"
    override val trustAidApprovedLabel = "મંજૂર રકમ"
    override val trustAidDecisionNoteLabel = "નિર્ણય નોંધ"
    override val trustAidWithdrawConfirmTitle = "અરજી પાછી ખેંચવી?"
    override val trustAidWithdrawConfirmMessage = "શું તમે ખરેખર આ વિદ્યાર્થી સહાય અરજી પાછી ખેંચવા માંગો છો?"
    override val trustAidStatusSubmitted = "સબમિટ થયેલ"
    override val trustAidStatusUnderReview = "સમીક્ષા હેઠળ"
    override val trustAidStatusApproved = "મંજૂર"
    override val trustAidStatusRejected = "નામંજૂર"
    override val trustAidStatusWithdrawn = "પાછી ખેંચેલ"
    override val trustAidStatusDisbursed = "ચૂકવાયેલ"
    override val trustAidApplyButton = "વિદ્યાર્થી સહાય માટે અરજી કરો"
    override val trustAidHideFormButton = "ફોર્મ બંધ કરો"
    override val trustAidFormTitle = "વિદ્યાર્થી સહાય અરજી ફોર્મ"
    override val trustAidRelationLabel = "અરજદારનો સંબંધ"
    override val trustAidRelSelf = "પોતે"
    override val trustAidRelParent = "માતા-પિતા"
    override val trustAidRelGuardian = "વાલી"
    override val trustAidRelOther = "અન્ય"
    override val trustAidStudentNameLabel = "વિદ્યાર્થીનું પૂરું નામ"
    override val trustAidCourseLabel = "કોર્સ / અભ્યાસક્રમ"
    override val trustAidAcademicYearLabel = "શૈક્ષણિક વર્ષ / સેમેસ્ટર"
    override val trustAidInstitutionLabel = "શાળા / કોલેજ"
    override val trustAidAmountNeededLabel = "જરૂરી રકમ (₹)"
    override val trustAidMaxAmountHintFormat = "મહત્તમ રકમ: %s"
    override val trustAidPurposeLabel = "સહાયનો હેતુ"
    override val trustAidPurposeTuition = "ટ્યુશન ફી"
    override val trustAidPurposeHostel = "હોસ્ટેલ"
    override val trustAidPurposeBooks = "પુસ્તકો"
    override val trustAidPurposeExamFee = "પરીક્ષા ફી"
    override val trustAidPurposeTransport = "વાહનવ્યવહાર"
    override val trustAidPurposeOther = "અન્ય"
    override val trustAidNeedStatementLabel = "જરૂરિયાતની વિગત"
    override val trustAidNeedStatementHint = "ઓછામાં ઓછા 20 અક્ષરો લખો"
    override val trustAidFamilyIncomeLabel = "કૌટુંબિક વાર્ષિક આવક"
    override val trustAidIncomeBelow1L = "₹1 લાખથી ઓછી"
    override val trustAidIncome1L3L = "₹1 લાખ – ₹3 લાખ"
    override val trustAidIncome3L5L = "₹3 લાખ – ₹5 લાખ"
    override val trustAidIncomeAbove5L = "₹5 લાખથી વધુ"
    override val trustAidIncomePreferNot = "જણાવવા માંગતા નથી"
    override val trustAidContactPhoneLabel = "સંપર્ક ફોન (વૈકલ્પિક)"
    override val trustAidPayeeDetailsLabel = "બેંક / ચૂકવણી વિગતો (વૈકલ્પિક)"
    override val trustAidDocumentsTitle = "દસ્તાવેજો (મહત્તમ 5)"
    override val trustAidDocumentsHint = "છબી અથવા PDF, દરેક મહત્તમ 5 MB"
    override val trustAidAddDocumentButton = "દસ્તાવેજ ઉમેરો"
    override val trustAidChooseFileButton = "ફાઇલ પસંદ કરો"
    override val trustAidDocTypeMarksheet = "માર્કશીટ"
    override val trustAidDocTypeFeeReceipt = "ફી રસીદ"
    override val trustAidDocTypeIncomeProof = "આવકનો દાખલો"
    override val trustAidDocTypeIdProof = "ઓળખ પુરાવો"
    override val trustAidDocTypeOther = "અન્ય"
    override val trustAidDeclarationText = "હું જાહેર કરું છું કે આપેલી માહિતી સાચી છે"
    override val trustAidSubmitButton = "અરજી સબમિટ કરો"
    override val trustAidSubmitting = "અરજી સબમિટ થઈ રહી છે..."
    override val trustAidSuccessMessage = "તમારી વિદ્યાર્થી સહાય અરજી સમીક્ષા માટે સબમિટ થઈ ગઈ છે."
    override val trustAidPartialDocsWarning = "તમારી અરજી સબમિટ થઈ ગઈ છે, પરંતુ નીચેના દસ્તાવેજો અપલોડ થઈ શક્યા નથી:"
    override val trustAidErrStudentName = "વિદ્યાર્થીનું પૂરું નામ દાખલ કરો (મહત્તમ 120 અક્ષરો)."
    override val trustAidErrCourse = "કોર્સ દાખલ કરો (મહત્તમ 160 અક્ષરો)."
    override val trustAidErrAcademicYear = "શૈક્ષણિક વર્ષ / સેમેસ્ટર દાખલ કરો (મહત્તમ 40 અક્ષરો)."
    override val trustAidErrInstitution = "શાળા / કોલેજનું નામ દાખલ કરો (મહત્તમ 200 અક્ષરો)."
    override val trustAidErrAmountMin = "કૃપા કરીને ઓછામાં ઓછી ₹1 રકમ દાખલ કરો."
    override val trustAidErrAmountMaxFormat = "રકમ %s થી વધુ ન હોઈ શકે."
    override val trustAidErrNeedStatement = "જરૂરિયાતની વિગત 20 થી 2000 અક્ષરોની હોવી જોઈએ."
    override val trustAidErrPhone = "માન્ય સંપર્ક ફોન દાખલ કરો (8 થી 15 અક્ષરો)."
    override val trustAidErrFileTooLarge = "દસ્તાવેજની સાઈઝ 5 MB થી વધુ ન હોઈ શકે."
    override val trustAidErrFileUnreadable = "પસંદ કરેલી ફાઇલ વાંચી શકાઈ નથી."
    override val trustAidErrDeclaration = "આગળ વધવા માટે જાહેરાત સ્વીકારવી જરૂરી છે."
    override val trustAidConfirmDialogCancel = "રદ કરો"
    // Phase 9: Admin Part 1
    override val moreMenuAdmin = "એડમિન"
    override val moreMenuAdminSubtitle = "ડેશબોર્ડ, કુટુંબ સંચાલન અને સુધારા"
    override val adminDashboardTitle = "એડમિન ડેશબોર્ડ"
    override val adminDashboardSummaryTitle = "સારાંશ"
    override val adminDashboardActionsTitle = "એડમિન સાધનો"
    override val adminDashboardRefreshCd = "રિફ્રેશ કરો"
    override val adminDashboardEmptyStats = "કોઈ આંકડા ઉપલબ્ધ નથી."
    override val adminTileAddFamily = "નવું કુટુંબ ઉમેરો"
    override val adminTileAddFamilySubtitle = "નવો કુટુંબ રેકોર્ડ બનાવો"
    override val adminTileCorrections = "સુધારા વિનંતીઓ"
    override val adminTileCorrectionsSubtitle = "સભ્યોના સૂચનોની સમીક્ષા કરો"
    override val adminTileArchiveBin = "આર્કાઇવ અને રિસાયકલ બિન"
    override val adminTileArchiveBinSubtitle = "આર્કાઇવ કરેલા અથવા કાઢી નાખેલા કુટુંબો પુનઃસ્થાપિત કરો"
    override val adminAddFamilyTitle = "નવું કુટુંબ ઉમેરો"
    override val adminEditFamilyTitle = "કુટુંબ સંપાદિત કરો"
    override val adminFamilySectionBasic = "મૂળભૂત માહિતી"
    override val adminFamilySectionLocation = "સરનામું અને સ્થળ"
    override val adminFamilySectionMobiles = "મોબાઇલ નંબરો (વધુમાં વધુ 10)"
    override val adminFamilySectionOccupations = "વ્યવસાયો (વધુમાં વધુ 10)"
    override val adminFieldHeadNameGu = "કુટુંબના વડાનું નામ (ગુજરાતી)"
    override val adminFieldHeadNameEn = "કુટુંબના વડાનું નામ (અંગ્રેજી)"
    override val adminFieldFatherNameGu = "પિતાનું નામ (ગુજરાતી)"
    override val adminFieldFatherNameEn = "પિતાનું નામ (અંગ્રેજી)"
    override val adminFieldSubCasteGu = "પેટા જ્ઞાતિ (ગુજરાતી)"
    override val adminFieldSubCasteEn = "પેટા જ્ઞાતિ (અંગ્રેજી)"
    override val adminFieldVillageCityGu = "ગામ / શહેર (ગુજરાતી)"
    override val adminFieldVillageCityEn = "ગામ / શહેર (અંગ્રેજી)"
    override val adminFieldAreaGu = "વિસ્તાર (ગુજરાતી)"
    override val adminFieldAreaEn = "વિસ્તાર (અંગ્રેજી)"
    override val adminFieldAddressGu = "સરનામું (ગુજરાતી)"
    override val adminFieldAddressEn = "સરનામું (અંગ્રેજી)"
    override val adminFieldHomeMapUrl = "ઘરનો નકશો URL (https://...)"
    override val adminFieldMobileNumber = "મોબાઇલ નંબર"
    override val adminFieldMobileLabel = "લેબલ (દા.ત. ઘર, ઓફિસ)"
    override val adminAddMobileButton = "મોબાઇલ નંબર ઉમેરો"
    override val adminFieldOccupationType = "વ્યવસાયનો પ્રકાર"
    override val adminOccTypeBusiness = "વ્યવસાય"
    override val adminOccTypeJob = "નોકરી"
    override val adminOccTypeProfession = "પ્રોફેશન"
    override val adminOccTypeOther = "અન્ય"
    override val adminFieldOccTitleGu = "હોદ્દો / શીર્ષક (ગુજરાતી)"
    override val adminFieldOccTitleEn = "હોદ્દો / શીર્ષક (અંગ્રેજી)"
    override val adminFieldOccOrgGu = "સંસ્થા / કંપની (ગુજરાતી)"
    override val adminFieldOccOrgEn = "સંસ્થા / કંપની (અંગ્રેજી)"
    override val adminAddOccupationButton = "વ્યવસાય ઉમેરો"
    override val adminFamilyCreateButton = "કુટુંબ બનાવો"
    override val adminFamilySaveButton = "ફેરફારો સાચવો"
    override val adminFamilySaving = "સાચવી રહ્યા છીએ..."
    override val adminFamilyCreatedFormat = "કુટુંબ બનાવવામાં આવ્યું (%s)"
    override val adminFamilySaved = "સાચવ્યું"
    override val adminErrHeadNameRequired = "કૃપા કરીને ઓછામાં ઓછું એક વડાનું નામ (ગુજરાતી અથવા અંગ્રેજી) દાખલ કરો."
    override val adminErrHomeMapHttps = "નકશાની લિંક https:// થી શરૂ થવી જોઈએ."
    override val adminDuplicateTitle = "સંભવિત ડુપ્લિકેટ કુટુંબો મળ્યા"
    override val adminDuplicateSubtitle = "આના જેવા રેકોર્ડ પહેલાથી અસ્તિત્વમાં છે. કૃપા કરીને ચકાસો:"
    override val adminDuplicateMatchedPrefix = "મેળ ખાતું: "
    override val adminDuplicateMatchedName = "નામ"
    override val adminDuplicateMatchedMobile = "મોબાઇલ"
    override val adminDuplicateMatchedVillage = "ગામ"
    override val adminDuplicateMatchedArea = "વિસ્તાર"
    override val adminDuplicateCreateAnyway = "તોપણ બનાવો"
    override val profileEditAction = "સંપાદિત કરો"
    override val profileAdminActionsCd = "એડમિન વિકલ્પો"
    override val profileActionArchive = "આર્કાઇવ કરો"
    override val profileActionMoveToBin = "રિસાયકલ બિનમાં ખસેડો"
    override val profileArchiveConfirmTitle = "કુટુંબ આર્કાઇવ કરવું?"
    override val profileArchiveConfirmMessage = "આ કુટુંબ ડિરેક્ટરીમાંથી છુપાવવામાં આવશે અને આર્કાઇવમાંથી પુનઃસ્થાપિત કરી શકાશે."
    override val profileBinConfirmTitle = "રિસાયકલ બિનમાં ખસેડવું?"
    override val profileBinConfirmMessage = "આ કુટુંબ રિસાયકલ બિનમાં ખસેડવામાં આવશે. તમે તેને પાછળથી રિસાયકલ બિનમાંથી પુનઃસ્થાપિત કરી શકો છો."
    override val profileSuggestCorrectionButton = "સુધારો સૂચવો"
    override val archiveBinTitle = "આર્કાઇવ અને રિસાયકલ બિન"
    override val archiveTabArchived = "આર્કાઇવ કરેલા"
    override val archiveTabRecycleBin = "રિસાયકલ બિન"
    override val archiveTabDeletedPeople = "કાઢેલી વ્યક્તિઓ"
    override val archiveEmptyTitle = "કોઈ આર્કાઇવ કુટુંબ નથી"
    override val archiveEmptyMessage = "આર્કાઇવ કરેલા કુટુંબના રેકોર્ડ અહીં દેખાશે."
    override val binEmptyTitle = "રિસાયકલ બિન ખાલી છે"
    override val binEmptyMessage = "કાઢી નાખેલા કુટુંબના રેકોર્ડ અહીં દેખાશે."
    override val archiveUpdatedAtFormat = "અપડેટ: %s"
    override val binDeletedAtFormat = "કાઢી નાખ્યું: %s"
    override val adminRestoreButton = "પુનઃસ્થાપિત કરો"
    override val adminDeleteForeverButton = "કાયમ માટે કાઢી નાખો"
    override val adminDeleteForeverTitle = "કાયમ માટે કાઢી નાખવું?"
    override val adminDeleteForeverMessage = "આ ક્રિયા ઉલટાવી શકાશે નહીં. પુષ્ટિ કરવા માટે નીચે બરાબર DELETE લખો."
    override val adminDeleteForeverPlaceholder = "DELETE લખો"
    override val deletedPeopleSearchPlaceholder = "કાઢેલી વ્યક્તિઓ શોધો..."
    override val deletedPeopleEmptyMessage = "રિસાયકલ બિન ખાલી છે."
    override val deletedPeopleReasonFormat = "કારણ: %s"
    override val deletedPeopleRestoredBanner = "વ્યક્તિ પુનઃસ્થાપિત કરવામાં આવી."
    override val deletedPeoplePermDeletedBanner = "વ્યક્તિ કાયમ માટે કાઢી નાખવામાં આવી."
    override val deletedPersonDeleteForeverMessage = "આ ક્રિયા ઉલટાવી શકાશે નહીં. વ્યક્તિ અને તેમના કુટુંબ લિંક તેમજ સંબંધો કાયમ માટે ભૂંસાઈ જશે. આગળ વધવા માટે DELETE લખો."
    override val suggestCorrectionTitle = "સુધારો સૂચવો"
    override val suggestCorrectionNoteLabel = "નોંધ (વૈકલ્પિક)"
    override val suggestCorrectionNoteHint = "વધુમાં વધુ 500 અક્ષરો"
    override val suggestCorrectionSubmitButton = "સૂચન સબમિટ કરો"
    override val suggestCorrectionNoChangesError = "કૃપા કરીને ઓછામાં ઓછું એક ફીલ્ડ બદલો."
    override val suggestCorrectionSuccessMessage = "આભાર. તમારા સૂચનની સમીક્ષા કરવામાં આવશે."
    override val correctionsInboxTitle = "સુધારા વિનંતીઓ"
    override val correctionsFilterAll = "બધા"
    override val correctionsStatusSubmitted = "સબમિટ કરેલ"
    override val correctionsStatusSubAdminRecommended = "સબ-એડમિન ભલામણ"
    override val correctionsStatusSubAdminRejected = "સબ-એડમિન અસ્વીકૃત"
    override val correctionsStatusApproved = "મંજૂર"
    override val correctionsStatusRejected = "નામંજૂર"
    override val correctionsEmptyTitle = "કોઈ સુધારા વિનંતી નથી"
    override val correctionsEmptyMessage = "પસંદ કરેલ સ્થિતિ માટે કોઈ વિનંતી મળી નથી."
    override val correctionDetailTitle = "સુધારાની વિગત"
    override val correctionMemberNoteTitle = "સભ્યની નોંધ"
    override val correctionSubAdminNoteTitle = "સબ-એડમિનની નોંધ"
    override val correctionDecisionNoteTitle = "નિર્ણય નોંધ"
    override val correctionChangesTableTitle = "સૂચવેલા ફેરફારો"
    override val correctionColField = "ફીલ્ડ"
    override val correctionColCurrent = "વર્તમાન"
    override val correctionColRequested = "સૂચવેલ"
    override val correctionReviewNoteLabel = "સમીક્ષા નોંધ (વૈકલ્પિક)"
    override val correctionDecisionNoteLabel = "નિર્ણય નોંધ (વૈકલ્પિક)"
    override val correctionActionRecommend = "ભલામણ કરો"
    override val correctionActionDoNotRecommend = "ભલામણ ન કરો"
    override val correctionActionApprove = "મંજૂર કરો"
    override val correctionActionReject = "નામંજૂર કરો"
    override val correctionApproveConfirmTitle = "સુધારો મંજૂર કરવો?"
    override val correctionApproveConfirmMessage = "મંજૂર કરવાથી આ ફેરફારો કુટુંબના રેકોર્ડમાં લાગુ થશે."
    // Phase 10: Admin Part 2 — Persons & Relationships
    override val adminTilePersonManagement = "વ્યક્તિ સંચાલન"
    override val adminTilePersonManagementSubtitle = "વ્યક્તિઓ ઉમેરો, સંપાદિત કરો, મોબાઇલ, ગોપનીયતા અને ખાતા જોડો"
    override val adminTileRelationships = "સંબંધો"
    override val adminTileRelationshipsSubtitle = "સંબંધની વિનંતીઓ, યાદી અને નવા પ્રસ્તાવો"
    override val personMgmtTitle = "વ્યક્તિ સંચાલન"
    override val personMgmtSearchPlaceholder = "નામ અથવા કોડથી વ્યક્તિ શોધો..."
    override val personMgmtAddButton = "વ્યક્તિ ઉમેરો"
    override val personMgmtAddTitle = "નવી વ્યક્તિ ઉમેરો"
    override val personMgmtDetailTitle = "વ્યક્તિની વિગતો"
    override val personMgmtEmptyTitle = "કોઈ વ્યક્તિ મળી નથી"
    override val personMgmtEmptyMessage = "અન્ય નામ અથવા કોડથી શોધવાનો પ્રયાસ કરો."
    override val personMgmtTabDetails = "વિગતો"
    override val personMgmtTabMobiles = "મોબાઇલ"
    override val personMgmtTabPrivacy = "ગોપનીયતા"
    override val personMgmtTabFamilies = "કુટુંબો"
    override val personMgmtTabAccount = "ખાતું"
    override val personFieldFirstNameGu = "પ્રથમ નામ (ગુજરાતી)"
    override val personFieldFirstNameEn = "પ્રથમ નામ (અંગ્રેજી)"
    override val personFieldMiddleNameGu = "મધ્ય નામ (ગુજરાતી)"
    override val personFieldMiddleNameEn = "મધ્ય નામ (અંગ્રેજી)"
    override val personFieldLastNameGu = "અટક (ગુજરાતી)"
    override val personFieldLastNameEn = "અટક (અંગ્રેજી)"
    override val personFieldGender = "જાતિ *"
    override val personGenderMale = "પુરુષ"
    override val personGenderFemale = "સ્ત્રી"
    override val personGenderOther = "અન્ય"
    override val personGenderUnknown = "અજ્ઞાત"
    override val personGenderNote = "નામ પરથી જાતિનો અંદાજ લગાવશો નહીં. જો જાણીતું ન હોય, તો અજ્ઞાત પસંદ કરો."
    override val personFieldDob = "જન્મ તારીખ (વૈકલ્પિક)"
    override val personFieldDod = "મૃત્યુ તારીખ (વૈકલ્પિક)"
    override val personFieldIsDeceased = "સ્વર્ગસ્થ"
    override val personFieldBioGu = "પરિચય (ગુજરાતી)"
    override val personFieldBioEn = "પરિચય (અંગ્રેજી)"
    override val personFieldStatus = "સ્થિતિ"
    override val personStatusActive = "સક્રિય"
    override val personStatusArchived = "આર્કાઇવ"
    override val personStatusDeceased = "સ્વર્ગસ્થ"
    override val personAssignedFamilyLabel = "સોંપાયેલ કુટુંબ *"
    override val personSelectFamilyButton = "કુટુંબ પસંદ કરો"
    override val personPickerFamilyTitle = "કુટુંબ પસંદ કરો"
    override val personPickerFamilySearchHint = "નામ અથવા કુટુંબ કોડથી શોધો..."
    override val personPickerFamilyEmpty = "કોઈ કુટુંબ મળ્યું નથી."
    override val personCreateButton = "વ્યક્તિ બનાવો"
    override val personSaveButton = "ફેરફારો સાચવો"
    override val personCreatedBanner = "વ્યક્તિ સફળતાપૂર્વક બનાવવામાં આવી."
    override val personUpdatedBanner = "વ્યક્તિની વિગતો સાચવાઈ ગઈ."
    override val personErrNameRequired = "કૃપા કરીને ઓછામાં ઓછું પ્રથમ નામ (ગુજરાતી અથવા અંગ્રેજી) દાખલ કરો."
    override val personErrGenderRequired = "કૃપા કરીને જાતિ પસંદ કરો."
    override val personErrFamilyRequired = "કૃપા કરીને સોંપાયેલ કુટુંબ પસંદ કરો."
    override val personDateSelectPlaceholder = "તારીખ પસંદ કરો"
    override val personDateClearCd = "તારીખ કાઢો"
    override val personDateOk = "પસંદ કરો"
    override val personMobilesEmptyTitle = "કોઈ મોબાઇલ નંબર નથી"
    override val personMobilesEmptyMessage = "આ વ્યક્તિ માટે હજી સુધી કોઈ મોબાઇલ નંબર ઉમેરાયો નથી."
    override val personMobilesAddButton = "મોબાઇલ ઉમેરો"
    override val personMobilesEditTitle = "મોબાઇલ સંપાદિત કરો"
    override val personMobilesAddTitle = "મોબાઇલ નંબર ઉમેરો"
    override val personMobilesVisibilityLabel = "દૃશ્યતા"
    override val personVisibilityPublic = "જાહેર"
    override val personVisibilityMembers = "સભ્યો"
    override val personVisibilityPrivate = "ખાનગી"
    override val personMobilesInvalidError = "કૃપા કરીને માન્ય 10 અંકનો ભારતીય મોબાઇલ નંબર દાખલ કરો."
    override val personMobilesDeleteTitle = "મોબાઇલ નંબર કાઢી નાખવો?"
    override val personMobilesDeleteMessage = "શું તમે ખરેખર આ મોબાઇલ નંબર દૂર કરવા માંગો છો?"
    override val personMobilesDeleteButton = "કાઢી નાખો"
    override val personPrivacyHeader = "ફીલ્ડ મુજબ ગોપનીયતા નિયંત્રણ"
    override val personPrivacyFieldName = "નામ"
    override val personPrivacyFieldGender = "જાતિ"
    override val personPrivacyFieldDob = "જન્મ તારીખ"
    override val personPrivacyFieldDod = "મૃત્યુ તારીખ"
    override val personPrivacyFieldPhoto = "ફોટો"
    override val personPrivacyFieldBio = "પરિચય"
    override val personPrivacyFieldMobile = "મોબાઇલ"
    override val personFamiliesEmptyTitle = "કોઈ કુટુંબ લિંક નથી"
    override val personFamiliesEmptyMessage = "આ વ્યક્તિ હજી કોઈ કુટુંબ સાથે જોડાયેલી નથી."
    override val personFamiliesAddButton = "કુટુંબ લિંક ઉમેરો"
    override val personFamiliesSetPrimary = "મુખ્ય બનાવો"
    override val personFamiliesPrimaryBadge = "મુખ્ય"
    override val personFamiliesDeleteTitle = "કુટુંબ લિંક કાઢી નાખવી?"
    override val personFamiliesDeleteMessage = "આ વ્યક્તિને આ કુટુંબ રેકોર્ડમાંથી અલગ કરવામાં આવશે."
    override val personAccountEmptyTitle = "કોઈ ખાતું જોડાયેલું નથી"
    override val personAccountEmptyMessage = "આ વ્યક્તિ માટે લૉગિન ખાતું જોડવા નીચે ક્લિક કરો."
    override val personAccountLinkButton = "ખાતું જોડો"
    override val personAccountPickerTitle = "સક્રિય ખાતું પસંદ કરો"
    override val personAccountPickerSearchHint = "નામ, લૉગિન અથવા મેમ્બર કોડ શોધો..."
    override val personAccountPickerEmpty = "કોઈ સક્રિય ખાતું મળ્યું નથી."
    override val personAccountVerifyButton = "ચકાસો (Verify)"
    override val personAccountVerifyTitle = "ખાતાની લિંક ચકાસવી?"
    override val personAccountVerifyMessage = "ચકાસાયેલ લિંક આ લૉગિનને આ વ્યક્તિના પોતાના વંશાવળી વૃક્ષ અને ગોપનીયતા સેટિંગ્સની ઍક્સેસ આપે છે."
    override val personAccountDeleteTitle = "ખાતાની લિંક કાઢી નાખવી?"
    override val personAccountDeleteMessage = "આ લિંક કાઢી નાખવાથી આ લૉગિન પાસેથી આ વ્યક્તિના વૃક્ષ અને ગોપનીયતાની જોડાયેલી ઍક્સેસ દૂર થશે."
    override val personAccountRejectTitle = "ખાતાની લિંક નામંજૂર કરવી?"
    override val personAccountNoteLabel = "નોંધ (વૈકલ્પિક)"
    override val deletePersonButton = "વ્યક્તિને કાઢી નાખો"
    override val deletePersonDialogTitle = "વ્યક્તિને કાઢી નાખવી?"
    override val deletePersonImpactLoading = "જોડાયેલા રેકોર્ડ તપાસી રહ્યું છે..."
    override val deletePersonImpactSummaryTitle = "અસરની વિગત"
    override val deletePersonImpactApprovedFamilyLinks = "મંજૂર કુટુંબ લિંક"
    override val deletePersonImpactPendingFamilyLinks = "બાકી કુટુંબ લિંક"
    override val deletePersonImpactApprovedRelationships = "મંજૂર સંબંધો"
    override val deletePersonImpactMobileNumbers = "મોબાઇલ નંબરો"
    override val deletePersonImpactVerifiedAccounts = "ચકાસાયેલા ખાતા"
    override val deletePersonImpactOwnedActiveBusinesses = "માલિકીના સક્રિય વ્યવસાયો"
    override val deletePersonLinkedAccountNote = "આ વ્યક્તિ સાથે લૉગિન ખાતું જોડાયેલું છે. ખાતું સક્રિય રહેશે; જરૂર હોય તો ખાતાઓ વિભાગમાંથી તેને અલગથી નિષ્ક્રિય કરો."
    override val deletePersonReasonLabel = "કાઢી નાખવાનું કારણ *"
    override val deletePersonReasonPlaceholder = "ઓછામાં ઓછા 3 અક્ષરો (વધુમાં વધુ 300)"
    override val deletePersonExplanation = "વ્યક્તિ રિસાયકલ બિનમાં જશે અને ડિરેક્ટરી, શોધ અને વંશાવળી વૃક્ષમાંથી અદૃશ્ય થઈ જશે. તમે તેમને પછીથી પુનઃસ્થાપિત કરી શકો છો."
    override val deletePersonConfirmButton = "રિસાયકલ બિનમાં ખસેડો"
    override val personMovedToRecycleBinBannerFormat = "%s ને રિસાયકલ બિનમાં ખસેડવામાં આવ્યા (ડેશબોર્ડ > આર્કાઇવ અને રિસાયકલ બિન > કાઢેલી વ્યક્તિઓ)."
    override val relationshipsTitle = "સંબંધો"
    override val relationshipsTabRequests = "વિનંતીઓ"
    override val relationshipsTabList = "યાદી"
    override val relationshipsTabAddPropose = "ઉમેરો / પ્રસ્તાવ"
    override val relTypeParentChild = "માતા-પિતા અને સંતાન"
    override val relTypeSpouse = "જીવનસાથી"
    override val relTypeParentChildHint = "વ્યક્તિ A માતા-પિતા છે અને વ્યક્તિ B સંતાન છે"
    override val relScopePending = "બાકી"
    override val relScopeHistory = "ઇતિહાસ"
    override val relActionAdd = "ઉમેરો"
    override val relActionChange = "બદલો"
    override val relActionEnd = "સમાપ્ત"
    override val relActionRemove = "દૂર કરો"
    override val relActionAddLong = "સંબંધ ઉમેરો"
    override val relActionChangeLong = "સંબંધ બદલો"
    override val relActionEndLong = "સંબંધ સમાપ્ત કરો"
    override val relActionRemoveLong = "સંબંધ દૂર કરો (ઇતિહાસ સચવાશે)"
    override val relRequestsEmptyTitle = "કોઈ સંબંધ વિનંતી નથી"
    override val relRequestsEmptyMessage = "આ વિભાગમાં કોઈ વિનંતી ઉપલબ્ધ નથી."
    override val relRequesterFormat = "વિનંતી કરનાર: %s"
    override val relRequesterNoteTitle = "વિનંતી નોંધ"
    override val relValidPeriodLabel = "માન્ય અવધિ"
    override val relDecideApproveTitle = "સંબંધ મંજૂર કરવો?"
    override val relDecideApproveMessage = "આ સંબંધની વિનંતી અંતિમ મંજૂર તરીકે લાગુ કરવામાં આવશે."
    override val relDecideRejectTitle = "સંબંધ નામંજૂર કરવો?"
    override val relDecideRejectMessage = "આ સંબંધની વિનંતી નામંજૂર કરવામાં આવશે."
    override val relReviewRecommendTitle = "સંબંધની ભલામણ કરવી?"
    override val relReviewDoNotRecommendTitle = "ભલામણ ન કરવી?"
    override val relListSearchPlaceholder = "નામ અથવા કોડથી સંબંધ શોધો..."
    override val relListStatusAll = "બધા"
    override val relListStatusApproved = "મંજૂર"
    override val relListStatusPending = "બાકી"
    override val relListShowingFormat = "%d માંથી %d બતાવે છે"
    override val relListEmptyTitle = "કોઈ સંબંધ મળ્યા નથી"
    override val relListEmptyMessage = "પસંદ કરેલ ફિલ્ટર માટે કોઈ સંબંધ નથી."
    override val relListActionChange = "બદલો"
    override val relListActionEnd = "સમાપ્ત"
    override val relListActionRemove = "દૂર કરો"
    override val relAddActionLabel = "ક્રિયા પસંદ કરો"
    override val relAddExistingLabel = "હાલનો સંબંધ *"
    override val relAddSelectExistingButton = "હાલનો સંબંધ પસંદ કરો"
    override val relAddExistingPickerTitle = "હાલનો સંબંધ પસંદ કરો"
    override val relAddPersonALabel = "વ્યક્તિ A *"
    override val relAddPersonAParentLabel = "વ્યક્તિ A (માતા-પિતા) *"
    override val relAddPersonBLabel = "વ્યક્તિ B *"
    override val relAddPersonBChildLabel = "વ્યક્તિ B (સંતાન) *"
    override val relAddSelectPersonButton = "વ્યક્તિ પસંદ કરો"
    override val relPersonPickerTitle = "વ્યક્તિ પસંદ કરો"
    override val relPersonPickerSearchHint = "નામ અથવા કોડથી વ્યક્તિ શોધો..."
    override val relPersonPickerEmpty = "કોઈ વ્યક્તિ મળી નથી."
    override val relAddTypeLabel = "સંબંધનો પ્રકાર"
    override val relAddValidFromLabel = "માન્ય શરૂઆત તારીખ (વૈકલ્પિક)"
    override val relAddValidToLabel = "માન્ય અંતિમ તારીખ (વૈકલ્પિક)"
    override val relAddNoteLabel = "પ્રસ્તાવ માટે નોંધ (વૈકલ્પિક)"
    override val relAddSubmitCreate = "સંબંધ બનાવો"
    override val relAddSubmitProposal = "પ્રસ્તાવ મોકલો"
    override val relAddConfirmCreateTitle = "સંબંધ સીધો બનાવવો?"
    override val relAddConfirmCreateMessage = "આ પ્રસ્તાવ વિના સંબંધને તરત જ અંતિમ મંજૂર તરીકે બનાવશે."
    override val relAddCreatedBanner = "સંબંધ સફળતાપૂર્વક બનાવવામાં આવ્યો."
    override val relAddProposalSentBanner = "પ્રસ્તાવ મોકલાઈ ગયો છે. અંતિમ મંજૂરી ન મળે ત્યાં સુધી તે વૃક્ષમાં દેખાશે નહીં."
    override val relErrPersonsRequired = "કૃપા કરીને વ્યક્તિ A અને વ્યક્તિ B બંને પસંદ કરો."
    override val relErrSamePerson = "વ્યક્તિ A અને વ્યક્તિ B અલગ વ્યક્તિઓ હોવા જોઈએ."
    override val relErrExistingRequired = "આ ક્રિયા માટે હાલનો સંબંધ પસંદ કરવો જરૂરી છે."
    override val relDuplicateExistingTitle = "આ જોડી માટે હાલના સંબંધો"
    // Phase 11: Events Management & Business Management
    override val eventsCreateButton = "કાર્યક્રમ બનાવો"
    override val eventFormCreateTitle = "નવો કાર્યક્રમ બનાવો"
    override val eventFormEditTitle = "કાર્યક્રમ સંપાદિત કરો"
    override val eventFieldTitleGu = "શીર્ષક (ગુજરાતી) *"
    override val eventFieldTitleEn = "શીર્ષક (અંગ્રેજી)"
    override val eventFieldDescGu = "વિગત (ગુજરાતી)"
    override val eventFieldDescEn = "વિગત (અંગ્રેજી)"
    override val eventFieldStartAt = "શરૂઆતની તારીખ અને સમય *"
    override val eventFieldEndAt = "અંતિમ તારીખ અને સમય (વૈકલ્પિક)"
    override val eventFieldPickDate = "તારીખ"
    override val eventFieldPickTime = "સમય"
    override val eventFieldVenueGu = "સ્થળ (ગુજરાતી)"
    override val eventFieldVenueEn = "સ્થળ (અંગ્રેજી)"
    override val eventFieldAddressGu = "સરનામું (ગુજરાતી)"
    override val eventFieldAddressEn = "સરનામું (અંગ્રેજી)"
    override val eventFieldImageUrl = "છબી URL (વૈકલ્પિક)"
    override val eventFieldEnableRsvp = "RSVP સક્રિય કરો"
    override val eventAudienceTitle = "આ કાર્યક્રમ કોણ જોઈ શકે?"
    override val eventAudienceFamily = "મારું કુટુંબ"
    override val eventAudienceSelected = "પસંદગીના પરિવારો"
    override val eventAudienceCommunity = "આખો સમાજ"
    override val eventAudienceReadOnlyHint = "કાર્યક્રમ બનાવ્યા પછી પ્રેક્ષક પ્રકાર અને કુટુંબ બદલી શકાતા નથી."
    override val eventAudienceAddFamily = "પરિવારો પસંદ કરો"
    override val eventAudienceAddPerson = "વ્યક્તિ ઉમેરો"
    override val eventAudiencePreviewFormat = "આશરે %d લોકો આ જોઈ શકશે"
    override val eventAudiencePreviewLoading = "પ્રેક્ષકોની ગણતરી થઈ રહી છે..."
    override val eventSaveDraftButton = "ડ્રાફ્ટ તરીકે સાચવો"
    override val eventPublishButton = "પ્રકાશિત કરો"
    override val eventSaveChangesButton = "ફેરફારો સાચવો"
    override val eventStatusDraft = "ડ્રાફ્ટ"
    override val eventErrTitleGuRequired = "કૃપા કરીને ગુજરાતી શીર્ષક દાખલ કરો."
    override val eventErrStartRequired = "કૃપા કરીને શરૂઆતની તારીખ અને સમય પસંદ કરો."
    override val eventErrEndBeforeStart = "અંતિમ સમય શરૂઆતના સમય પછીનો હોવો જોઈએ."
    override val eventErrFamilyRequired = "કૃપા કરીને એક કુટુંબ પસંદ કરો."
    override val eventErrTargetsRequired = "ઓછામાં ઓછો એક પરિવાર પસંદ કરો."
    override val eventErrNoChanges = "કોઈ ફેરફાર કરવામાં આવ્યો નથી."
    override val eventSimilarTitle = "સમાન કાર્યક્રમો મળ્યા"
    override val eventSimilarSubtitle = "આના જેવા કાર્યક્રમો પહેલાથી અસ્તિત્વમાં છે. શું તમે આગળ વધવા માંગો છો?"
    override val eventSimilarContinue = "તોપણ આગળ વધો"
    override val eventSimilarGoBack = "પાછા જાઓ"
    override val eventManageCd = "કાર્યક્રમ સંચાલન"
    override val eventManageEdit = "સંપાદિત કરો"
    override val eventManagePublish = "પ્રકાશિત કરો"
    override val eventManageCancel = "કાર્યક્રમ રદ કરો"
    override val eventManageHistory = "ફેરફારનો ઇતિહાસ"
    override val eventManageCoOrganizers = "સહ-આયોજકો"
    override val eventPublishConfirmTitle = "કાર્યક્રમ પ્રકાશિત કરવો?"
    override val eventPublishConfirmMessage = "પ્રકાશિત કરવાથી આ કાર્યક્રમ પસંદ કરેલા સભ્યોને દેખાશે."
    override val eventCancelDialogTitle = "કાર્યક્રમ રદ કરવો?"
    override val eventCancelReasonLabel = "રદ કરવાનું કારણ (વૈકલ્પિક)"
    override val eventCancelConfirmButton = "કાર્યક્રમ રદ કરો"
    override val eventHistoryTitle = "ફેરફારનો ઇતિહાસ"
    override val eventHistoryEmptyTitle = "કોઈ ઇતિહાસ નથી"
    override val eventHistoryEmptyMessage = "આ કાર્યક્રમ માટે હજી સુધી કોઈ ફેરફાર નોંધાયેલ નથી."
    override val eventCoOrganizersTitle = "સહ-આયોજકો"
    override val eventCoOrganizersAddButton = "સહ-આયોજક ઉમેરો"
    override val eventCoOrganizersSearchHint = "નામ અથવા મેમ્બર કોડથી શોધો..."
    override val eventCoOrganizersEmptyTitle = "કોઈ સહ-આયોજક નથી"
    override val eventCoOrganizersEmptyMessage = "આ કાર્યક્રમનું સંચાલન કરવામાં મદદ કરવા સહ-આયોજક ઉમેરો."
    override val eventCoOrganizersRemoveTitle = "સહ-આયોજક દૂર કરવા?"
    override val eventCoOrganizersRemoveMessage = "આ વ્યક્તિ હવે આ કાર્યક્રમનું સંચાલન કરી શકશે નહીં."
    override val eventCoOrganizersRemoveButton = "દૂર કરો"
    override val businessAddListingButton = "+ લિસ્ટિંગ ઉમેરો"
    override val businessFormCreateTitle = "વ્યવસાય ઉમેરો"
    override val businessFormEditTitle = "વ્યવસાય સંપાદિત કરો"
    override val businessFieldNameGu = "વ્યવસાયનું નામ (ગુજરાતી) *"
    override val businessFieldNameEn = "વ્યવસાયનું નામ (અંગ્રેજી) *"
    override val businessFieldSubCategory = "પેટા-શ્રેણી (વૈકલ્પિક)"
    override val businessFieldDescGu = "વિગત (ગુજરાતી)"
    override val businessFieldDescEn = "વિગત (અંગ્રેજી)"
    override val businessFieldAddressGu = "સરનામું (ગુજરાતી)"
    override val businessFieldAddressEn = "સરનામું (અંગ્રેજી)"
    override val businessFieldAreaGu = "વિસ્તાર (ગુજરાતી)"
    override val businessFieldAreaEn = "વિસ્તાર (અંગ્રેજી)"
    override val businessFieldCityGu = "શહેર (ગુજરાતી)"
    override val businessFieldCityEn = "શહેર (અંગ્રેજી)"
    override val businessFieldPincode = "પિનકોડ (6 અંક)"
    override val businessFieldMapUrl = "નકશાની લિંક (https://...)"
    override val businessFieldPhone = "ફોન નંબર (10 અંક)"
    override val businessFieldWhatsapp = "WhatsApp નંબર (10 અંક)"
    override val businessFieldEmail = "ઇમેઇલ"
    override val businessFieldWebsite = "વેબસાઇટ (http:// અથવા https://)"
    override val businessFieldHomeBased = "ઘરેથી સંચાલિત વ્યવસાય"
    override val businessHomeBasedNotice = "જાહેર પ્રોફાઇલમાં ફક્ત વિસ્તાર/શહેર અને WhatsApp/કૉલ દેખાશે. શેરીનું સરનામું માલિક અને એડમિન માટે સંગ્રહિત રહેશે."
    override val businessFieldWorkingHours = "કામકાજના કલાકો"
    override val businessFieldYearEstablished = "સ્થાપનાનું વર્ષ"
    override val businessFieldOffersDelivery = "ડિલિવરી ઉપલબ્ધ છે"
    override val businessFieldOffersOnline = "ઓનલાઇન સેવા ઉપલબ્ધ છે"
    override val businessFieldEmergency24x7 = "24x7 કટોકટી સેવા"
    override val businessFieldLogoUrl = "લોગો URL (વૈકલ્પિક)"
    override val businessFieldPhotoUrls = "ફોટો URLs (વૈકલ્પિક)"
    override val businessAddPhotoUrlButton = "ફોટો URL ઉમેરો"
    override val businessFormSubmitButton = "લિસ્ટિંગ સબમિટ કરો"
    override val businessFormSaveButton = "ફેરફારો સાચવો"
    override val businessCreatedPendingBanner = "સબમિટ થઈ ગયું. એડમિનની મંજૂરી પછી તમારું લિસ્ટિંગ દેખાશે."
    override val businessUpdatedBanner = "વ્યવસાયની વિગતો સાચવાઈ ગઈ."
    override val businessErrNameGuRequired = "કૃપા કરીને ગુજરાતી નામ દાખલ કરો."
    override val businessErrNameEnRequired = "કૃપા કરીને શોધ માટે અંગ્રેજી નામ દાખલ કરો."
    override val businessErrContactRequired = "ફોન અથવા WhatsApp નંબરમાંથી ઓછામાં ઓછો એક નંબર જરૂરી છે."
    override val businessErrInvalidPhone = "કૃપા કરીને માન્ય 10 અંકનો ભારતીય ફોન નંબર દાખલ કરો."
    override val businessErrInvalidWhatsapp = "કૃપા કરીને માન્ય 10 અંકનો ભારતીય WhatsApp નંબર દાખલ કરો."
    override val businessErrInvalidPincode = "પિનકોડ બરાબર 6 અંકનો હોવો જોઈએ."
    override val businessErrInvalidMapUrl = "નકશાની લિંક https:// થી શરૂ થવી જોઈએ."
    override val businessErrInvalidWebsite = "વેબસાઇટ http:// અથવા https:// થી શરૂ થવી જોઈએ."
    override val businessErrInvalidYearFormat = "સ્થાપનાનું વર્ષ 1800 થી %d વચ્ચે હોવું જોઈએ."
    override val businessErrNoChanges = "કોઈ ફેરફાર કરવામાં આવ્યો નથી."
    override val businessOwnerPanelTitle = "માલિક પેનલ"
    override val businessOwnerEditButton = "લિસ્ટિંગ સંપાદિત કરો"
    override val businessStatViews = "વ્યૂ"
    override val businessStatWhatsapp = "WhatsApp"
    override val businessStatCalls = "કૉલ"
    override val businessStatSaves = "સેવ"
    override val businessStatRecommends = "ભલામણ"
    override val adminTileBusinessListings = "વ્યવસાય યાદીઓ"
    override val adminTileBusinessListingsSubtitle = "વ્યવસાય લિસ્ટિંગ ચકાસો, મંજૂર કરો અથવા નામંજૂર કરો"
    override val adminBusinessModTitle = "વ્યવસાય યાદીઓ"
    override val adminBusinessSearchHint = "નામ, શ્રેણી અથવા શહેર શોધો..."
    override val adminBusinessStatusLive = "લાઇવ"
    override val adminBusinessStatusPending = "બાકી"
    override val adminBusinessStatusArchived = "આર્કાઇવ"
    override val adminBusinessStatusRejected = "નામંજૂર"
    override val adminBusinessStatusDraft = "ડ્રાફ્ટ"
    override val adminBusinessActionVerify = "ચકાસો"
    override val adminBusinessActionApprove = "મંજૂર કરો"
    override val adminBusinessActionArchive = "આર્કાઇવ કરો"
    override val adminBusinessActionReject = "નામંજૂર કરો"
    override val adminBusinessActionMovePending = "બાકીમાં ખસેડો"
    override val adminBusinessRejectDialogTitle = "લિસ્ટિંગ નામંજૂર કરવું?"
    override val adminBusinessRejectReasonLabel = "નામંજૂરીનું કારણ (ઓછામાં ઓછા 5 અક્ષરો)"
    override val adminBusinessRejectMinChars = "કૃપા કરીને ઓછામાં ઓછા 5 અક્ષરો દાખલ કરો."
    override val adminBusinessRejectionReasonPrefix = "કારણ: "
    override val adminBusinessEmptyTitle = "કોઈ વ્યવસાય લિસ્ટિંગ નથી"
    override val adminBusinessEmptyMessage = "આ ફિલ્ટર માટે કોઈ વ્યવસાય લિસ્ટિંગ મળ્યું નથી."
    // Trust officer tools (Phase 12)
    override val trustTabOfficerTools = "અધિકારી સાધનો"
    override val officerChipEntries = "વ્યવહાર"
    override val officerChipApprovals = "મંજૂરી"
    override val officerChipDonations = "દાન"
    override val officerChipStudentAid = "વિદ્યાર્થી સહાય"
    override val officerChipBalances = "બેલેન્સ"
    override val officerNoAccessMessage = "તમારી પાસે ટ્રસ્ટ અધિકારી સાધનોની પરવાનગી નથી."
    override val officerEntriesInProgress = "પ્રગતિમાં"
    override val officerEntriesApproved = "મંજૂર થયેલ"
    override val officerEntriesAddButton = "વ્યવહાર ઉમેરો"
    override val officerEntriesEmptyInProgress = "પ્રગતિમાં કોઈ વ્યવહાર નથી."
    override val officerEntriesEmptyApproved = "કોઈ મંજૂર વ્યવહાર મળ્યો નથી."
    override val officerFormAddTitle = "નવો વ્યવહાર"
    override val officerFormEditTitle = "વ્યવહાર સુધારો"
    override val officerFormFundLabel = "ફંડ *"
    override val officerFormDateLabel = "તારીખ (YYYY-MM-DD) *"
    override val officerFormDirectionLabel = "દિશા *"
    override val officerFormAmountLabel = "રકમ (₹) *"
    override val officerFormCategoryLabel = "શ્રેણી *"
    override val officerFormDescGuLabel = "વિગત (ગુજરાતી)"
    override val officerFormDescEnLabel = "વિગત (અંગ્રેજી)"
    override val officerFormVoucherLabel = "વાઉચર નંબર"
    override val officerFormInternalRefLabel = "આંતરિક સંદર્ભ (ફક્ત અધિકારીઓ)"
    override val officerFormInternalRefHelper = "ફક્ત અધિકારીઓ માટે"
    override val officerFormAttachmentLabel = "વાઉચર / પુરાવો (વૈકલ્પિક)"
    override val officerFormAttachmentHint = "છબી અથવા PDF, મહત્તમ 10 MB"
    override val officerFormChooseFile = "ફાઇલ પસંદ કરો"
    override val officerFormChangeFile = "ફાઇલ બદલો"
    override val officerFormRemoveFile = "ફાઇલ દૂર કરો"
    override val officerFormSaveButton = "સાચવો"
    override val officerFormSaving = "સાચવી રહ્યું છે..."
    override val officerFormErrFundRequired = "કૃપા કરીને ફંડ પસંદ કરો."
    override val officerFormErrCategoryRequired = "કૃપા કરીને શ્રેણી પસંદ કરો."
    override val officerFormErrAmountInvalid = "રકમ 0 કરતાં વધુ અને વધુમાં વધુ 2 દશાંશ સુધી હોવી જોઈએ."
    override val officerFormErrDateFuture = "તારીખ ભવિષ્યની હોઈ શકે નહીં."
    override val officerFormErrDateRequired = "કૃપા કરીને માન્ય તારીખ પસંદ કરો."
    override val officerFormErrFileTooLarge = "ફાઇલ 10 MB કરતાં નાની હોવી જોઈએ."
    override val officerFormErrFileUnreadable = "પસંદ કરેલી ફાઇલ વાંચી શકાઈ નથી."
    override val officerFormErrStatementFileRequired = "બેંક સ્ટેટમેન્ટ ફાઇલ જરૂરી છે."
    override val officerFormErrBalanceInvalid = "કૃપા કરીને માન્ય ક્લોઝિંગ બેલેન્સ દાખલ કરો."
    override val officerActionEdit = "સુધારો"
    override val officerActionSubmitForApproval = "મંજૂરી માટે મોકલો"
    override val officerActionSubmit = "મોકલો"
    override val officerActionWithdraw = "પાછું ખેંચો"
    override val officerActionDelete = "કાઢી નાખો"
    override val officerActionCreateReversal = "રિવર્સલ બનાવો"
    override val officerActionViewAttachment = "ફાઇલ જુઓ"
    override val officerActionApprove = "મંજૂર કરો"
    override val officerActionReject = "નામંજૂર કરો"
    override val officerActionConfirm = "પુષ્ટિ કરો"
    override val officerActionStartReview = "સમીક્ષા શરૂ કરો"
    override val officerActionRecordPayment = "ચુકવણી નોંધો"
    override val officerStatusDraft = "ડ્રાફ્ટ"
    override val officerStatusPendingApproval = "મંજૂરી બાકી"
    override val officerStatusApproved = "મંજૂર"
    override val officerStatusRejected = "નામંજૂર"
    override val officerStatusSubmitted = "સબમિટ કરેલ"
    override val officerStatusUnderReview = "સમીક્ષા હેઠળ"
    override val officerStatusWithdrawn = "પાછું ખેંચેલ"
    override val officerStatusDisbursed = "ચૂકવાયેલ"
    override val officerDeleteConfirmTitle = "કાઢી નાખવાની પુષ્ટિ"
    override val officerDeleteConfirmMessage = "શું તમે ખરેખર આ નોંધ કાઢી નાખવા માંગો છો?"
    override val officerApproveConfirmTitle = "મંજૂર કરવું?"
    override val officerApproveConfirmMessage = "શું તમે આ નોંધને મંજૂર કરવાની પુષ્ટિ કરો છો?"
    override val officerRejectDialogTitle = "નામંજૂર કરવાનું કારણ"
    override val officerRejectReasonLabel = "કારણ (જરૂરી)"
    override val officerRejectReasonRequired = "કૃપા કરીને નામંજૂરીનું કારણ દાખલ કરો."
    override val officerReversalDialogTitle = "રિવર્સલ નોંધ બનાવો"
    override val officerReversalReasonLabel = "રિવર્સલનું કારણ (ઓછામાં ઓછા 5 અક્ષરો)"
    override val officerReversalReasonMinChars = "કૃપા કરીને ઓછામાં ઓછા 5 અક્ષરોનું કારણ દાખલ કરો."
    override val officerReversalSentBanner = "રિવર્સલ મંજૂરી માટે મોકલવામાં આવ્યું છે."
    override val officerWaitingAnotherApprover = "બીજા અધિકારીની મંજૂરીની રાહ જોવાઈ રહી છે"
    override val officerApprovalsPendingTxns = "મંજૂરી માટે બાકી વ્યવહારો"
    override val officerApprovalsPendingStatements = "મંજૂરી માટે બાકી બેંક સ્ટેટમેન્ટ"
    override val officerApprovalsEmpty = "મંજૂરી માટે કોઈ નોંધ બાકી નથી."
    override val officerApprovalsStatementBalanceLabel = "ક્લોઝિંગ બેલેન્સ"
    override val officerApprovalsAsOfLabel = "તારીખ સુધી"
    override val officerPledgesEmpty = "ચકાસણી માટે કોઈ દાન બાકી નથી."
    override val officerPledgePaidOnLabel = "ચુકવણી તારીખ"
    override val officerPledgeUtrLabel = "UTR"
    override val officerPledgePanLabel = "PAN"
    override val officerPledgeShowNameLabel = "નામ બતાવો"
    override val officerPledgeShowAmountLabel = "રકમ બતાવો"
    override val officerPledgeYes = "હા"
    override val officerPledgeNo = "ના"
    override val officerPledgeConfirmTitle = "દાનની પુષ્ટિ કરવી?"
    override val officerPledgeConfirmMessage = "શું તમે આ દાન મળ્યું હોવાની પુષ્ટિ કરો છો?"
    override val officerPledgeConfirmedBannerFormat = "પુષ્ટિ થઈ. રસીદ નં. %s. લેજર નોંધ હવે બીજા અધિકારીની મંજૂરીની રાહ જુએ છે."
    override val officerPledgeRejectTitle = "દાન નામંજૂર કરવું?"
    override val officerPledgeRejectReasonLabel = "નામંજૂરીનું કારણ (દાતાને દેખાશે)"
    override val officerAidFilterOpen = "ખુલ્લી"
    override val officerAidFilterRejectedWithdrawn = "નામંજૂર / પાછી ખેંચેલ"
    override val officerAidFilterDisbursed = "ચૂકવાયેલ"
    override val officerAidFilterAll = "બધી"
    override val officerAidEmpty = "આ ફિલ્ટર માટે કોઈ અરજી મળી નથી."
    override val officerAidApplicantLabel = "અરજદાર"
    override val officerAidPhoneLabel = "સંપર્ક નંબર"
    override val officerAidPayeeLabel = "ચુકવણી વિગતો"
    override val officerAidIncomeLabel = "આવક વર્ગ"
    override val officerAidPurposeLabel = "હેતુ"
    override val officerAidNeedLabel = "જરૂરિયાતની વિગત"
    override val officerAidRequestedLabel = "માંગેલી રકમ"
    override val officerAidApprovedLabel = "મંજૂર રકમ"
    override val officerAidDecisionNoteLabel = "નિર્ણય નોંધ"
    override val officerAidDocumentsToggle = "દસ્તાવેજો"
    override val officerAidDocumentsEmpty = "કોઈ દસ્તાવેજ જોડાયેલ નથી."
    override val officerAidSelfNote = "તમારી પોતાની અરજી પર તમે નિર્ણય લઈ શકતા નથી."
    override val officerAidApprovedAmountLabel = "મંજૂર કરવાની રકમ (₹)"
    override val officerAidApprovedAmountRangeFormat = "રકમ ₹1 થી %s વચ્ચે હોવી જોઈએ."
    override val officerAidNoteLabel = "નોંધ (અરજદારને દેખાશે; નામંજૂર માટે જરૂરી)"
    override val officerAidNoteRequiredToReject = "નામંજૂર કરવા માટે નોંધ દાખલ કરવી જરૂરી છે."
    override val officerAidDisburseTitle = "ચુકવણી નોંધવી?"
    override val officerAidDisburseMessage = "મંજૂર રકમની ચુકવણી નોંધવી? લેજર નોંધ મંજૂરી માટે બીજા અધિકારી પાસે જશે."
    override val officerAidDisbursedBannerFormat = "ચુકવણી નોંધાઈ (નોંધ #%s). મંજૂરી માટે બીજા અધિકારી પાસે મોકલાઈ."
    override val officerBalancesAddTitle = "બેંક સ્ટેટમેન્ટ ઉમેરો"
    override val officerBalancesAsOfDateLabel = "તારીખ સુધી (YYYY-MM-DD) *"
    override val officerBalancesClosingBalanceLabel = "ક્લોઝિંગ બેલેન્સ (₹) *"
    override val officerBalancesStatementFileLabel = "બેંક સ્ટેટમેન્ટ ફાઇલ (જરૂરી) *"
    override val officerBalancesSaveSubmitButton = "સાચવો અને મંજૂરી માટે મોકલો"
    override val officerBalancesMyStatements = "મારા બેંક સ્ટેટમેન્ટ"
    override val officerBalancesEmpty = "હજુ કોઈ બેંક સ્ટેટમેન્ટ ઉમેરાયું નથી."
    override val officerBalancesSubmittedBanner = "બેંક સ્ટેટમેન્ટ સાચવાયું અને મંજૂરી માટે મોકલાયું."
    override val officerRejectionReasonPrefix = "નામંજૂરીનું કારણ: "
    // Phase 13: Super Admin setup & Family Visibility
    override val adminSuperSectionTitle = "સુપર એડમિન સેટઅપ"
    override val adminTileAccounts = "ખાતાઓ"
    override val adminTileAccountsSubtitle = "સભ્ય અને સબ-એડમિન ખાતાઓ બનાવો અને સંચાલિત કરો"
    override val adminTileAssignments = "સોંપણી"
    override val adminTileAssignmentsSubtitle = "સબ-એડમિન માટે વિસ્તાર, કુટુંબ અને પરવાનગીઓ"
    override val adminTilePrivacyRules = "ગોપનીયતા નિયમો"
    override val adminTilePrivacyRulesSubtitle = "ક્ષેત્ર અને ગામ આધારિત ગોપનીયતા નિયમો"
    override val adminTileSubCastes = "પેટા જ્ઞાતિ નામો"
    override val adminTileSubCastesSubtitle = "પેટા જ્ઞાતિનું નામ બદલો અથવા મર્જ કરો"
    override val adminTileSearchWords = "શોધ શબ્દો"
    override val adminTileSearchWordsSubtitle = "શોધ માટે સમાનાર્થી શબ્દો ઉમેરો"
    override val adminTileSettings = "સેટિંગ્સ"
    override val adminTileSettingsSubtitle = "વૈશ્વિક દૃશ્યતા અને સભ્ય વિકલ્પો"
    override val saFilterAll = "બધા"
    override val saStatusActive = "સક્રિય"
    override val saStatusInactive = "નિષ્ક્રિય"
    override val saAccountsEmpty = "કોઈ ખાતું મળ્યું નથી."
    override val saLoadMore = "વધુ લોડ કરો"
    override val saCreateAccountButton = "નવું ખાતું"
    override val saCreateAccountTitle = "નવું ખાતું બનાવો"
    override val saAccountCreatedBanner = "ખાતું સફળતાપૂર્વક બની ગયું."
    override val saDeactivateConfirmTitle = "ખાતું નિષ્ક્રિય કરવું?"
    override val saDeactivateConfirmMessage = "આ ખાતું નિષ્ક્રિય કર્યા પછી વપરાશકર્તા સાઇન ઇન કરી શકશે નહીં."
    override val saDeactivateAction = "નિષ્ક્રિય કરો"
    override val saDisplayNameLabel = "દર્શાવવાનું નામ *"
    override val saRoleLabel = "ભૂમિકા *"
    override val saLoginIdLabel = "લોગિન આઈડી (મોબાઇલ અથવા મેમ્બર આઈડી) *"
    override val saLoginIdMemberHint = "વપરાશકર્તા લોગિન સમયે આ દાખલ કરશે"
    override val saLoginIdOptionalLabel = "લોગિન આઈડી (વૈકલ્પિક)"
    override val saEmailRequiredLabel = "ઈમેલ *"
    override val saMemberCodeOptionalLabel = "મેમ્બર કોડ (વૈકલ્પિક)"
    override val saPasswordLabel = "પાસવર્ડ (10 થી 128 અક્ષરો) *"
    override val saConfirmPasswordLabel = "પાસવર્ડ ફરી દાખલ કરો *"
    override val saShowPasswordCd = "પાસવર્ડ બતાવો"
    override val saHidePasswordCd = "પાસવર્ડ છુપાવો"
    override val saResetPasswordButton = "પાસવર્ડ રીસેટ"
    override val saResetPasswordTitle = "પાસવર્ડ રીસેટ કરો"
    override val saResetPasswordSuccess = "પાસવર્ડ રીસેટ થઈ ગયો."
    override val saErrDisplayName = "નામ 2 થી 120 અક્ષરોનું હોવું જોઈએ."
    override val saErrPasswordLength = "પાસવર્ડ 10 થી 128 અક્ષરોનો હોવો જોઈએ."
    override val saErrPasswordMismatch = "બંને પાસવર્ડ સરખા નથી."
    override val saErrMemberCode = "મેમ્બર કોડ 5 થી 32 અક્ષરોનો (અક્ષરો, અંકો, +, _, -) હોવો જોઈએ."
    override val saErrLoginIdRequired = "સભ્ય માટે લોગિન આઈડી જરૂરી છે."
    override val saErrEmailRequired = "સબ-એડમિન માટે માન્ય ઈમેલ જરૂરી છે."
    override val saAssignmentsEmpty = "હજુ કોઈ સબ-એડમિન સોંપણી નથી."
    override val saAssignmentCreateButton = "નવી સોંપણી"
    override val saAssignmentCreateTitle = "સબ-એડમિન સોંપણી ઉમેરો"
    override val saAssignmentPickSubAdmin = "સબ-એડમિન પસંદ કરો *"
    override val saAssignmentPickSubAdminTitle = "સબ-એડમિન પસંદ કરો"
    override val saAssignmentScopeTitle = "કાર્યક્ષેત્ર (ઓછામાં ઓછું એક જરૂરી)"
    override val saAssignmentScopeHint = "કુટુંબ, ગામ અથવા વિસ્તારમાંથી ઓછામાં ઓછું એક પસંદ કરો"
    override val saAssignmentPickFamily = "કુટુંબ શોધો અને પસંદ કરો"
    override val saAssignmentClearFamily = "કુટુંબ દૂર કરો"
    override val saAssignmentVillageKeyLabel = "ગામ / શહેર કી"
    override val saAssignmentAreaKeyLabel = "વિસ્તાર કી"
    override val saAssignmentPermissionsTitle = "પરવાનગીઓ"
    override val saAssignmentDeleteTitle = "સોંપણી કાઢી નાખવી?"
    override val saAssignmentDeleteMessage = "શું તમે ખરેખર આ સબ-એડમિન સોંપણી કાઢી નાખવા માંગો છો?"
    override val saAssignmentCreatedBanner = "સોંપણી ઉમેરાઈ ગઈ."
    override val saAssignmentErrSubAdminRequired = "કૃપા કરીને સબ-એડમિન પસંદ કરો."
    override val saAssignmentErrScopeRequired = "ઓછામાં ઓછું એક કુટુંબ, ગામ અથવા વિસ્તાર દાખલ કરો."
    override val saPermView = "જુઓ"
    override val saPermEdit = "સુધારો"
    override val saPermUploadPhoto = "ફોટો અપલોડ"
    override val saPermManageMobile = "મોબાઇલ સંચાલન"
    override val saPermReviewCorrections = "સુધારા સમીક્ષા"
    override val saPermRestore = "પુનઃસ્થાપિત"
    override val saPrivacyEmpty = "કોઈ ગોપનીયતા નિયમ નથી."
    override val saPrivacyCreateButton = "નવો નિયમ"
    override val saPrivacyCreateTitle = "ગોપનીયતા નિયમ ઉમેરો"
    override val saPrivacyEditTitle = "ગોપનીયતા નિયમ સુધારો"
    override val saPrivacyEnabled = "ચાલુ"
    override val saPrivacyDisabled = "બંધ"
    override val saPrivacyMatchedPeopleFormat = "%d વ્યક્તિઓને લાગુ"
    override val saPrivacyRuleNameLabel = "નિયમનું નામ *"
    override val saPrivacyGenderLabel = "જાતિ ફિલ્ટર"
    override val saPrivacyVillageLabel = "ગામ ફિલ્ટર"
    override val saPrivacyAnyOption = "કોઈપણ"
    override val saPrivacyFieldsLabel = "ક્ષેત્રો (ઓછામાં ઓછું એક) *"
    override val saPrivacyVisibilityLabel = "દૃશ્યતા *"
    override val saPrivacyPreviewFormat = "આ નિયમ %d વ્યક્તિઓ (%d કુટુંબો) ને લાગુ પડશે"
    override val saPrivacyPreviewLoading = "અંદાજ ગણાઈ રહ્યો છે..."
    override val saPrivacySaveButton = "સાચવો"
    override val saPrivacySaveApplyButton = "સાચવો અને તરત લાગુ કરો"
    override val saPrivacyApplyNowButton = "તરત લાગુ કરો"
    override val saPrivacyApplyConfirmTitle = "નિયમ તરત લાગુ કરવો?"
    override val saPrivacyApplyConfirmFormat = "આ તરત જ %d વ્યક્તિઓની ગોપનીયતા બદલી દેશે."
    override val saPrivacyAppliedBannerFormat = "%d વ્યક્તિઓની ગોપનીયતા અપડેટ થઈ."
    override val saPrivacySavedBanner = "નિયમ સચવાઈ ગયો."
    override val saPrivacyDeleteTitle = "નિયમ કાઢી નાખવો?"
    override val saPrivacyDeleteMessage = "શું તમે ખરેખર આ ગોપનીયતા નિયમ કાઢી નાખવા માંગો છો?"
    override val saPrivacyErrNameRequired = "નિયમનું નામ દાખલ કરો."
    override val saPrivacyErrFieldsRequired = "ઓછામાં ઓછું એક ક્ષેત્ર પસંદ કરો."
    override val saVisibilityPublic = "જાહેર"
    override val saVisibilityMembers = "સભ્યો"
    override val saVisibilityPrivate = "ખાનગી"
    override val saFieldMobile = "મોબાઇલ"
    override val saFieldPhoto = "ફોટો"
    override val saFieldName = "નામ"
    override val saFieldGender = "જાતિ"
    override val saFieldDob = "જન્મ તારીખ"
    override val saFieldDod = "મૃત્યુ તારીખ"
    override val saFieldBiography = "જીવન પરિચય"
    override val saSubCastesSearchHint = "પેટા જ્ઞાતિ શોધો..."
    override val saSubCastesEmpty = "કોઈ પેટા જ્ઞાતિ મળી નથી."
    override val saSubCastesFamilyCountFormat = "%d કુટુંબો"
    override val saSubCastesRenameAction = "નામ બદલો / મર્જ"
    override val saSubCastesRenameTitle = "પેટા જ્ઞાતિ નામ બદલો / મર્જ"
    override val saSubCastesNewGuLabel = "નવું ગુજરાતી નામ *"
    override val saSubCastesNewEnLabel = "નવું અંગ્રેજી નામ *"
    override val saSubCastesBothRequired = "ગુજરાતી અને અંગ્રેજી બંને નામ જરૂરી છે."
    override val saSubCastesConfirmTitle = "નામ બદલવાની પુષ્ટિ"
    override val saSubCastesConfirmFormat = "%d કુટુંબો અપડેટ થશે. સમાન નવા નામવાળા રેકોર્ડ મર્જ થઈ જશે."
    override val saSubCastesUpdatedBannerFormat = "%d કુટુંબો અપડેટ થયા."
    override val saSynonymsEmpty = "કોઈ શોધ શબ્દ નથી."
    override val saSynonymsTermALabel = "શબ્દ A *"
    override val saSynonymsTermBLabel = "શબ્દ B *"
    override val saSynonymsAddButton = "ઉમેરો"
    override val saSynonymsErrRequired = "બંને શબ્દો દાખલ કરવા જરૂરી છે."
    override val saSynonymsErrSame = "બંને શબ્દો અલગ હોવા જોઈએ."
    override val saSynonymsDeleteTitle = "શબ્દ જોડી કાઢી નાખવી?"
    override val saSynonymsDeleteMessage = "શું તમે ખરેખર આ સમાનાર્થી જોડી કાઢી નાખવા માંગો છો?"
    override val saSettingsFieldSectionTitle = "વૈશ્વિક ક્ષેત્ર દૃશ્યતા"
    override val saSettingsPublicHint = "ચાલુ = જાહેર • બંધ = ફક્ત સભ્યો"
    override val saSettingsAllowProposals = "સભ્યોને સંબંધ પ્રસ્તાવિત કરવાની મંજૂરી આપો"
    override val saSettingsSaveButton = "સેટિંગ્સ સાચવો"
    override val saSettingsSavedBanner = "સચવાયું"
    override val saFieldHeadName = "કુટુંબ વડાનું નામ"
    override val saFieldFatherName = "પિતાનું નામ"
    override val saFieldSubCaste = "પેટા જ્ઞાતિ"
    override val saFieldVillageCity = "ગામ / શહેર"
    override val saFieldArea = "વિસ્તાર"
    override val saFieldAddress = "સરનામું"
    override val saFieldHomeMapUrl = "નકશાની લિંક"
    override val saFieldMobileNumbers = "મોબાઇલ નંબર"
    override val saFieldOccupation = "વ્યવસાય"
    override val saFieldOccupations = "વ્યવસાયો"
    override val saFieldPersonProfile = "વ્યક્તિ પ્રોફાઇલ"
    override val profileMenuVisibility = "દૃશ્યતા"
    override val familyVisibilityTitle = "કુટુંબ દૃશ્યતા"
    override val familyVisibilityRecordTitle = "સંપૂર્ણ રેકોર્ડ દૃશ્યતા"
    override val familyVisibilityFieldsTitle = "ક્ષેત્ર મુજબ દૃશ્યતા"
    override val familyVisibilityPublicConfirmTitle = "જાહેર બનાવવું?"
    override val familyVisibilityPublicConfirmMessage = "આ કુટુંબનો રેકોર્ડ જાહેર દૃશ્યતામાં ખસેડવામાં આવશે. શું તમે પુષ્ટિ કરો છો?"
    override val familyVisibilityUpdatedBanner = "દૃશ્યતા અપડેટ થઈ."
    // Coming soon tabs
    override val comingSoonBadge = "ટૂંક સમયમાં"
    override val eventsComingSoonMessage = "સમાજના આગામી કાર્યક્રમો અને મેળાવડા અહીં ટૂંક સમયમાં ઉપલબ્ધ થશે."
    override val businessComingSoonMessage = "સમાજના વ્યવસાયો અને સેવાઓની યાદી અહીં ટૂંક સમયમાં ઉપલબ્ધ થશે."
    override val moreComingSoonMessage = "વધુ સુવિધાઓ અને સેટિંગ્સ અહીં ટૂંક સમયમાં ઉમેરવામાં આવશે."
    // Phase 15 Part A: Guest browsing & Admin bulk import info
    override val guestLoginButton = "લૉગિન"
    override val guestLoginSubtitle = "સભ્ય અથવા એડમિન ખાતામાં સાઇન ઇન કરો"
    override val guestNoResults = "કોઈ પરિણામ મળ્યું નથી"
    override val guestLoginToUse = "આ સુવિધા વાપરવા માટે લૉગિન કરો"
    override val adminInfoBulkImportTitle = "બલ્ક ઇમ્પોર્ટ"
    override val adminInfoBulkImportSubtitle = "બલ્ક ઇમ્પોર્ટ ફક્ત વેબ એપમાં ઉપલબ્ધ છે."
    // Phase 15 Part B: Synnera public ads & Brand Hub
    override val moreMenuSynnera = "Synnera"
    override val moreMenuSynneraSubtitle = "બ્રાન્ડ હબ, ઉત્પાદનો, ડિઝાઇન અને ઑફર્સ"
    override val synneraSponsoredLabel = "પ્રાયોજિત"
    override val synneraLearnMore = "વધુ જાણો"
    override val synneraDetails = "વિગતો"
    override val synneraBrandHubUnavailable = "સામગ્રી હાલમાં ઉપલબ્ધ નથી."
    override val synneraBrandHubLoading = "લોડ થઈ રહ્યું છે..."
    override val synneraContactWebsite = "વેબસાઇટ"
    override val synneraContactWhatsApp = "WhatsApp"
    override val synneraContactCall = "કૉલ કરો"
    override val synneraOpenBrochureCd = "બ્રોશર ખોલો"
    // Phase 16 Part A: Family and person photo upload
    override val photoSectionTitle = "ફોટો"
    override val photoChangeAction = "ફોટો બદલો"
    override val photoUploadAction = "ફોટો અપલોડ કરો"
    override val photoRemoveAction = "ફોટો દૂર કરો"
    override val photoUploadingLabel = "ફોટો અપલોડ થઈ રહ્યો છે..."
    override val photoRemovingLabel = "ફોટો દૂર થઈ રહ્યો છે..."
    override val photoUpdatedBanner = "ફોટો અપડેટ થયો."
    override val photoRemovedBanner = "ફોટો દૂર થયો."
    override val photoNoPhotoHint = "હજી કોઈ ફોટો ઉમેર્યો નથી."
    override val photoRemoveConfirmTitle = "ફોટો દૂર કરવો?"
    override val photoRemoveConfirmMessage = "શું તમે ખરેખર આ ફોટો દૂર કરવા માંગો છો?"
    override val photoErrAdminOnly = "ફક્ત એડમિન જ ફોટો અપલોડ કરી શકે છે."
    override val photoErrInvalidType = "કૃપા કરીને JPEG, PNG અથવા WEBP છબી પસંદ કરો."
    override val photoErrTooLarge = "ફોટો ખૂબ મોટો છે. નાની છબી પસંદ કરો."
    override val photoErrUnavailable = "અત્યારે અપલોડ ઉપલબ્ધ નથી."
    override val photoErrUploadFailed = "ફોટો અપલોડ થઈ શક્યો નહીં. કૃપા કરીને ફરી પ્રયાસ કરો."
    // Phase 16 Part B: Member relationship proposals
    override val moreMenuSuggestRelationship = "સંબંધ સૂચવો"
    override val moreMenuSuggestRelationshipSubtitle = "વંશાવળી માટે નવો સંબંધ સૂચવો"
    override val memberRelTitle = "સંબંધ સૂચવો"
    override val memberRelSubtitle = "તમારું સૂચન એડમિનની મંજૂરી પછી વંશાવળીમાં દેખાશે."
    override val memberRelTypeLabel = "સંબંધનો પ્રકાર"
    override val memberRelTypeParentChild = "માતા-પિતા અને સંતાન"
    override val memberRelTypeSpouse = "જીવનસાથી"
    override val memberRelParentLabel = "માતા-પિતા"
    override val memberRelChildLabel = "સંતાન"
    override val memberRelPerson1Label = "વ્યક્તિ 1"
    override val memberRelPerson2Label = "વ્યક્તિ 2"
    override val memberRelSearchPlaceholder = "નામ લખીને શોધો..."
    override val memberRelSearchMinCharsHint = "શોધવા માટે ઓછામાં ઓછા 2 અક્ષર લખો."
    override val memberRelSearchEmpty = "કોઈ વ્યક્તિ મળી નથી."
    override val memberRelNoteLabel = "નોંધ (વૈકલ્પિક)"
    override val memberRelNotePlaceholder = "એડમિન માટે કોઈ વધારાની માહિતી..."
    override val memberRelSubmitButton = "સૂચન મોકલો"
    override val memberRelSubmitting = "મોકલી રહ્યું છે..."
    override val memberRelSuccessMessage = "આભાર. તમારા સૂચનની એડમિન દ્વારા સમીક્ષા કરવામાં આવશે અને મંજૂરી પછી જ તે વંશાવળીમાં દેખાશે."
    override val memberRelSuggestAnotherButton = "બીજો સંબંધ સૂચવો"
    override val memberRelErrSelectBoth = "કૃપા કરીને બંને વ્યક્તિ પસંદ કરો."
    override val memberRelErrDifferentPeople = "બે અલગ વ્યક્તિ પસંદ કરો."
    override val memberRelErrDuplicate = "આ સંબંધ પહેલેથી જ અસ્તિત્વમાં છે અથવા સમીક્ષા માટે બાકી છે."
    override val memberRelRemovePersonCd = "પસંદ કરેલ વ્યક્તિ દૂર કરો"
    // Phase 17 Part A & B: Synnera Admin
    override val adminTileSynnera = "Synnera"
    override val adminTileSynneraSubtitle = "ઝડપી જાહેરાત, અભિયાન, ઉત્પાદનો, પ્લેસમેન્ટ અને એનાલિટિક્સ"
    override val synneraAdminTitle = "Synnera સંચાલન"
    override val synneraTabQuickAd = "ઝડપી જાહેરાત"
    override val synneraTabCampaigns = "અભિયાન"
    override val synneraTabAds = "જાહેરાતો"
    override val synneraTabProducts = "ઉત્પાદનો"
    override val synneraTabPlacements = "પ્લેસમેન્ટ"
    override val synneraTabAnalytics = "એનાલિટિક્સ"
    override val synneraPlacementDirectoryBanner = "ડિરેક્ટરી બેનર"
    override val synneraPlacementBrandHub = "બ્રાન્ડ હબ"
    override val synneraPlacementBusinessSponsored = "વ્યવસાય પ્રાયોજિત કાર્ડ"
    override val synneraStatusAll = "બધા"
    override val synneraStatusDraft = "ડ્રાફ્ટ"
    override val synneraStatusPendingReview = "સમીક્ષા બાકી"
    override val synneraStatusApproved = "મંજૂર"
    override val synneraStatusScheduled = "નિર્ધારિત"
    override val synneraStatusPublished = "પ્રકાશિત"
    override val synneraStatusPaused = "થોભાવેલ"
    override val synneraStatusRejected = "નામંજૂર"
    override val synneraStatusArchived = "આર્કાઇવ્ડ"
    override val synneraQuickStatusActive = "સક્રિય"
    override val synneraQuickStatusEnded = "પૂર્ણ"
    override val synneraQuickStatusStartsLater = "પછીથી શરૂ"
    override val synneraQuickStatusOff = "બંધ"
    override val synneraActionCreate = "બનાવો"
    override val synneraActionEdit = "સંપાદિત કરો"
    override val synneraActionSave = "સાચવો"
    override val synneraActionApprove = "મંજૂર કરો"
    override val synneraActionPublish = "પ્રકાશિત કરો"
    override val synneraActionSchedule = "શેડ્યૂલ કરો"
    override val synneraActionPause = "થોભાવો"
    override val synneraActionResume = "ફરી શરૂ કરો"
    override val synneraActionReject = "નામંજૂર કરો"
    override val synneraActionArchive = "આર્કાઇવ કરો"
    override val synneraActionAds = "જાહેરાતો"
    override val synneraActionRefresh = "રિફ્રેશ કરો"
    override val synneraActionAddSpecRow = "વિશિષ્ટતા ઉમેરો"
    override val synneraQuickAdAddButton = "નવી ઝડપી જાહેરાત"
    override val synneraQuickAdCreateTitle = "ઝડપી જાહેરાત બનાવો"
    override val synneraQuickAdEditTitle = "ઝડપી જાહેરાત સંપાદિત કરો"
    override val synneraQuickAdEmpty = "હજી કોઈ ઝડપી જાહેરાત નથી."
    override val synneraQuickAdShowNow = "હમણાં બતાવો"
    override val synneraQuickAdEndDateOptional = "અંતિમ તારીખ (વૈકલ્પિક)"
    override val synneraQuickAdSavedLive = "સાચવાયું. જાહેરાત હવે લાઇવ છે. તે જોવા માટે ડિરેક્ટરી ફરી ખોલો."
    override val synneraQuickAdSavedOff = "સાચવાયું, પરંતુ જાહેરાત બંધ છે."
    override val synneraQuickAdArchiveTitle = "જાહેરાત આર્કાઇવ કરવી?"
    override val synneraQuickAdArchiveMessage = "આ જાહેરાત આર્કાઇવ થઈ જશે અને વપરાશકર્તાઓને દેખાશે નહીં."
    override val synneraCampaignAddButton = "નવું અભિયાન"
    override val synneraCampaignCreateTitle = "અભિયાન બનાવો"
    override val synneraCampaignEditTitle = "અભિયાન સંપાદિત કરો"
    override val synneraCampaignEmpty = "કોઈ અભિયાન મળ્યું નથી."
    override val synneraCampaignSlugLabel = "સ્લગ (slug)"
    override val synneraCampaignSlugHint = "દા.ત. diwali-offer-2026"
    override val synneraCampaignNameLabel = "અભિયાનનું નામ"
    override val synneraCampaignStatusLabel = "સ્થિતિ"
    override val synneraCampaignStartsAtLabel = "શરૂઆત તારીખ અને સમય (વૈકલ્પિક)"
    override val synneraCampaignEndsAtLabel = "અંતિમ તારીખ અને સમય (વૈકલ્પિક)"
    override val synneraCampaignPriorityLabel = "પ્રાથમિકતા"
    override val synneraCampaignPlacementsLabel = "પ્લેસમેન્ટ"
    override val synneraCampaignEnabledLabel = "સક્રિય"
    override val synneraCampaignTransitionConfirmTitle = "કાર્યવાહીની પુષ્ટિ કરો"
    override val synneraCampaignTransitionConfirmMessage = "શું તમે ખરેખર આ અભિયાનની સ્થિતિ બદલવા માંગો છો?"
    override val synneraCampaignRejectReasonLabel = "નામંજૂરીનું કારણ (ઓછામાં ઓછા 5 અક્ષર)"
    override val synneraCampaignRejectReasonError = "ઓછામાં ઓછા 5 અક્ષરનું કારણ લખો."
    override val synneraAdAddButton = "નવી જાહેરાત"
    override val synneraAdCreateTitle = "જાહેરાત બનાવો"
    override val synneraAdEditTitle = "જાહેરાત સંપાદિત કરો"
    override val synneraAdEmpty = "આ અભિયાન માટે કોઈ જાહેરાત નથી."
    override val synneraAdSelectCampaignLabel = "અભિયાન પસંદ કરો"
    override val synneraAdNoCampaignsHint = "પહેલા અભિયાન બનાવો."
    override val synneraAdFormatLabel = "ફોર્મેટ"
    override val synneraAdFormatImage = "છબી (Image)"
    override val synneraAdFormatText = "ટેક્સ્ટ (Text)"
    override val synneraAdFormatProduct = "ઉત્પાદન (Product)"
    override val synneraAdFormatOffer = "ઑફર (Offer)"
    override val synneraAdTitleGuLabel = "શીર્ષક (ગુજરાતી)"
    override val synneraAdTitleEnLabel = "શીર્ષક (અંગ્રેજી)"
    override val synneraAdBodyGuLabel = "વિગત (ગુજરાતી)"
    override val synneraAdBodyEnLabel = "વિગત (અંગ્રેજી)"
    override val synneraAdCtaGuLabel = "બટન લખાણ (ગુજરાતી)"
    override val synneraAdCtaEnLabel = "બટન લખાણ (અંગ્રેજી)"
    override val synneraAdImageUrlLabel = "છબીની લિંક (વૈકલ્પિક)"
    override val synneraAdImageAltGuLabel = "છબી વર્ણન (ગુજરાતી)"
    override val synneraAdImageAltEnLabel = "છબી વર્ણન (અંગ્રેજી)"
    override val synneraAdDestTypeLabel = "ગંતવ્ય પ્રકાર"
    override val synneraAdDestValueLabel = "ગંતવ્ય મૂલ્ય"
    override val synneraAdDestBrandHub = "બ્રાન્ડ હબ"
    override val synneraAdDestWebsite = "વેબસાઇટ"
    override val synneraAdDestWhatsApp = "WhatsApp"
    override val synneraAdDestPhone = "ફોન"
    override val synneraAdDestProduct = "ઉત્પાદન"
    override val synneraAdDestBrochure = "બ્રોશર"
    override val synneraAdSortOrderLabel = "ક્રમ (Sort order)"
    override val synneraErrSlugInvalid = "સ્લગમાં ફક્ત નાના અંગ્રેજી અક્ષરો, અંકો અને એકલ હાઇફન હોઈ શકે છે (દા.ત. diwali-offer-2026)."
    override val synneraErrNameRequired = "નામ ફરજિયાત છે."
    override val synneraErrTitleRequired = "ગુજરાતી અથવા અંગ્રેજીમાંથી ઓછામાં ઓછું એક શીર્ષક ફરજિયાત છે."
    override val synneraErrPlacementRequired = "ઓછામાં ઓછું એક પ્લેસમેન્ટ પસંદ કરો."
    override val synneraErrEndBeforeStart = "અંતિમ સમય શરૂઆતના સમય પછીનો હોવો જોઈએ."
    override val synneraErrEndMustBeFuture = "અંતિમ તારીખ ભવિષ્યની હોવી જોઈએ."
    override val synneraErrImageLinkInvalid = "છબીની લિંક સીધી છબી લિંક હોવી જોઈએ (https://... જે .jpg, .png અથવા .webp પર સમાપ્ત થાય, અથવા ImageKit લિંક). વેબસાઇટ પેજની લિંક કામ કરશે નહીં."
    override val synneraErrHttpsUrlInvalid = "લિંક https:// થી શરૂ થવી જોઈએ."
    override val synneraErrWhatsAppInvalid = "WhatsApp માટે 10 થી 15 અંકો અથવા https://wa.me/ કે https://api.whatsapp.com/ લિંક દાખલ કરો."
    override val synneraErrPhoneInvalid = "ફોન નંબરમાં વૈકલ્પિક + પછી 10 થી 15 અંકો હોવા જોઈએ."
    override val synneraErrDestValueRequired = "ગંતવ્ય મૂલ્ય ફરજિયાત છે."
    override val synneraErrCategoryRequired = "શ્રેણી ફરજિયાત છે."
    override val synneraErrInvalidJson = "માન્ય JSON ઑબ્જેક્ટ દાખલ કરો."
    override val synneraProductAddButton = "નવું ઉત્પાદન"
    override val synneraProductCreateTitle = "ઉત્પાદન ઉમેરો"
    override val synneraProductEditTitle = "ઉત્પાદન સંપાદિત કરો"
    override val synneraProductEmpty = "કોઈ ઉત્પાદન મળ્યું નથી."
    override val synneraProductNameEnLabel = "નામ (અંગ્રેજી) *"
    override val synneraProductNameGuLabel = "નામ (ગુજરાતી)"
    override val synneraProductCategoryLabel = "શ્રેણી *"
    override val synneraProductDescGuLabel = "વર્ણન (ગુજરાતી)"
    override val synneraProductDescEnLabel = "વર્ણન (અંગ્રેજી)"
    override val synneraProductImageUrlLabel = "મુખ્ય છબી લિંક (https://)"
    override val synneraProductUrlLabel = "ઉત્પાદન લિંક (https://)"
    override val synneraProductSpecsTitle = "વિશિષ્ટતાઓ (Specifications)"
    override val synneraProductSpecKeyLabel = "કી (દા.ત. Size)"
    override val synneraProductSpecValueLabel = "મૂલ્ય"
    override val synneraPlacementEmpty = "કોઈ પ્લેસમેન્ટ સેટિંગ મળ્યું નથી."
    override val synneraPlacementSettingsJsonLabel = "સેટિંગ્સ JSON"
    override val synneraPlacementEditJsonAction = "JSON સંપાદિત કરો"
    override val synneraPlacementDisableTitle = "પ્લેસમેન્ટ બંધ કરવું?"
    override val synneraPlacementDisableMessage = "આ દરેક માટે આ સ્થળે જાહેરાતો બતાવવાનું બંધ કરશે."
    override val synneraPlacementSavedBanner = "પ્લેસમેન્ટ સેટિંગ સાચવાયું."
    override val synneraAnalyticsAllCampaigns = "બધા અભિયાન"
    override val synneraAnalyticsCampaignLabel = "અભિયાન"
    override val synneraAnalyticsFromDate = "તારીખથી (From)"
    override val synneraAnalyticsToDate = "તારીખ સુધી (To)"
    override val synneraAnalyticsEmpty = "આ સમયગાળા માટે કોઈ ડેટા નથી."
    override val synneraSavedBanner = "સાચવાયું."
    // Phase 17 Part C: Brand Hub Content Admin
    override val synneraTabDesigns = "ડિઝાઇન"
    override val synneraTabBrochures = "બ્રોશર"
    override val synneraTabEducation = "શિક્ષણ"
    override val synneraTabBrand = "બ્રાન્ડ"
    override val synneraBrandHubVisibilityNote = "માત્ર પ્રકાશિત અને સક્રિય કરેલી વસ્તુઓ જ જાહેર બ્રાન્ડ હબમાં દેખાય છે."
    override val synneraPreviewBrandHubButton = "બ્રાન્ડ હબ પૂર્વાવલોકન"
    override val synneraActionHide = "છુપાવો"
    override val synneraDesignAddButton = "નવી ડિઝાઇન"
    override val synneraDesignCreateTitle = "ડિઝાઇન ઉમેરો"
    override val synneraDesignEditTitle = "ડિઝાઇન સુધારો"
    override val synneraDesignEmpty = "હજી કોઈ ડિઝાઇન નથી."
    override val synneraDesignImageUrlLabel = "છબી લિંક (https://) *"
    override val synneraDesignCaptionGuLabel = "કેપ્શન (ગુજરાતી)"
    override val synneraDesignCaptionEnLabel = "કેપ્શન (અંગ્રેજી)"
    override val synneraDesignCategoryLabel = "શ્રેણી"
    override val synneraBrochureAddButton = "નવું બ્રોશર"
    override val synneraBrochureCreateTitle = "બ્રોશર ઉમેરો"
    override val synneraBrochureEditTitle = "બ્રોશર સુધારો"
    override val synneraBrochureEmpty = "હજી કોઈ બ્રોશર નથી."
    override val synneraBrochureTitleEnLabel = "શીર્ષક (અંગ્રેજી) *"
    override val synneraBrochureTitleGuLabel = "શીર્ષક (ગુજરાતી)"
    override val synneraBrochureLanguageLabel = "ભાષા"
    override val synneraBrochureLangGu = "ગુજરાતી (gu)"
    override val synneraBrochureLangEn = "અંગ્રેજી (en)"
    override val synneraBrochureLangBoth = "બંને (both)"
    override val synneraBrochureFileUrlLabel = "PDF અથવા ફાઇલ લિંક *"
    override val synneraBrochureOpenFileButton = "ફાઇલ ખોલો"
    override val synneraEducationAddButton = "નવો લેખ"
    override val synneraEducationCreateTitle = "શિક્ષણ લેખ ઉમેરો"
    override val synneraEducationEditTitle = "શિક્ષણ લેખ સુધારો"
    override val synneraEducationEmpty = "હજી કોઈ શિક્ષણ લેખ નથી."
    override val synneraEducationSlugLabel = "સ્લગ (દા.ત. how-to-choose-a-mattress) *"
    override val synneraEducationBodyGuLabel = "વિગત (ગુજરાતી)"
    override val synneraEducationBodyEnLabel = "વિગત (અંગ્રેજી)"
    override val synneraBrandEmpty = "બ્રાન્ડ સેટિંગ્સ લોડ કરી શકાયા નથી."
    override val synneraBrandKeyBrandName = "બ્રાન્ડનું નામ"
    override val synneraBrandKeyTagline = "ટેગલાઇન"
    override val synneraBrandKeyAbout = "વિશે લખાણ"
    override val synneraBrandKeyWebsite = "વેબસાઇટ"
    override val synneraBrandKeyWhatsApp = "WhatsApp નંબર"
    override val synneraBrandKeyPhone = "ફોન"
    override val synneraBrandKeyPrimaryColor = "મુખ્ય રંગ"
    override val synneraBrandKeyGoldColor = "એક્સેન્ટ રંગ"
    override val synneraBrandValueEnLabel = "અંગ્રેજી લખાણ"
    override val synneraBrandValueGuLabel = "ગુજરાતી લખાણ"
    override val synneraBrandCardSaved = "સાચવાયું"
    override val synneraErrBrandImageUrlRequired = "છબી લિંક જરૂરી છે અને https:// થી શરૂ થવી જોઈએ."
    override val synneraErrBrochureFileUrlRequired = "ફાઇલ લિંક જરૂરી છે અને https:// થી શરૂ થવી જોઈએ."
    override val synneraErrTitleEnRequired = "અંગ્રેજી શીર્ષક જરૂરી છે."
    override val synneraErrBrandWhatsAppDigitsOnly = "માત્ર 10 થી 15 અંકો લખો અથવા ખાલી રાખો."
    override val synneraErrHexColorInvalid = "રંગ #RRGGBB ફોર્મેટમાં હોવો જોઈએ (દા.ત. #330066)."
    // Phase 18 Part A: Trust Setup (Super Admin)
    override val trustTabSetup = "સેટઅપ"
    override val trustSetupSectionProfile = "ટ્રસ્ટ પ્રોફાઇલ"
    override val trustSetupSectionTrustees = "ટ્રસ્ટીઓ"
    override val trustSetupSectionReports = "અહેવાલો"
    override val trustSetupSectionEducationFund = "શિક્ષણ ફંડ"
    override val trustSetupSectionAidSettings = "વિદ્યાર્થી સહાય સેટિંગ્સ"
    override val trustSetupSectionOfficers = "અધિકારીઓ"
    override val trustSetupSaved = "સાચવાયું"
    override val trustSetupSaveButton = "સાચવો"
    override val trustSetupSaving = "સાચવી રહ્યું છે..."
    override val trustSetupUploadFileButton = "ફાઇલ પસંદ કરો"
    override val trustSetupUploadingFile = "અપલોડ થઈ રહ્યું છે..."
    override val trustSetupFileTooLarge = "ફાઇલ 10 MB અથવા તેનાથી નાની હોવી જોઈએ."
    override val trustSetupFileUnreadable = "પસંદ કરેલી ફાઇલ વાંચી શકાઈ નથી."
    override val trustSetupCertificateUploaded = "પ્રમાણપત્ર અપલોડ થયેલ છે"
    override val trustSetupProfileNameGu = "ટ્રસ્ટનું નામ (ગુજરાતી)"
    override val trustSetupProfileNameEn = "ટ્રસ્ટનું નામ (અંગ્રેજી)"
    override val trustSetupProfileRegNo = "નોંધણી નંબર"
    override val trustSetupProfileRegDate = "નોંધણી તારીખ"
    override val trustSetupProfileAddressGu = "સરનામું (ગુજરાતી)"
    override val trustSetupProfileAddressEn = "સરનામું (અંગ્રેજી)"
    override val trustSetupProfilePanLast4 = "PAN ના છેલ્લા 4 અક્ષર/અંક"
    override val trustSetupProfile12aNo = "12A નોંધણી નંબર"
    override val trustSetupProfile80gNo = "80G નોંધણી નંબર"
    override val trustSetupProfile80gValidUntil = "80G માન્યતા તારીખ"
    override val trustSetupProfileCertLabel = "નોંધણી પ્રમાણપત્ર (વૈકલ્પિક)"
    override val trustSetupErrPanLast4 = "PAN ના છેલ્લા 4 અક્ષર બરાબર 4 અક્ષર અથવા અંક હોવા જોઈએ."
    override val trustSetupTrusteeAddButton = "ટ્રસ્ટી ઉમેરો"
    override val trustSetupTrusteeCreateTitle = "નવા ટ્રસ્ટી ઉમેરો"
    override val trustSetupTrusteeEditTitle = "ટ્રસ્ટી સુધારો"
    override val trustSetupTrusteeEmpty = "હજી કોઈ ટ્રસ્ટી ઉમેર્યા નથી."
    override val trustSetupTrusteeInactiveChip = "નિષ્ક્રિય"
    override val trustSetupTrusteeDeleteTitle = "ટ્રસ્ટી કાઢી નાખવા?"
    override val trustSetupTrusteeDeleteMessage = "શું તમે ખરેખર આ ટ્રસ્ટીને કાઢી નાખવા માંગો છો?"
    override val trustSetupTrusteeNameGu = "નામ (ગુજરાતી) *"
    override val trustSetupTrusteeNameEn = "નામ (અંગ્રેજી) *"
    override val trustSetupTrusteeRoleKey = "હોદ્દો *"
    override val trustSetupTrusteeRoleLabelGu = "કસ્ટમ હોદ્દો (ગુજરાતી)"
    override val trustSetupTrusteeRoleLabelEn = "કસ્ટમ હોદ્દો (અંગ્રેજી)"
    override val trustSetupTrusteeTermStart = "મુદત શરૂઆત"
    override val trustSetupTrusteeTermEnd = "મુદત અંત"
    override val trustSetupTrusteePhonePublic = "જાહેર ફોન (ફક્ત ટ્રસ્ટીની સંમતિથી)"
    override val trustSetupTrusteeSortOrder = "ક્રમ (Sort order)"
    override val trustSetupTrusteeIsActive = "સક્રિય"
    override val trustSetupTrusteePhotoLabel = "ફોટો (વૈકલ્પિક)"
    override val trustSetupTrusteePhotoUploaded = "ફોટો અપલોડ થયેલ છે"
    override val trustSetupRolePresident = "પ્રમુખ"
    override val trustSetupRoleVicePresident = "ઉપપ્રમુખ"
    override val trustSetupRoleSecretary = "મંત્રી"
    override val trustSetupRoleJointSecretary = "સહમંત્રી"
    override val trustSetupRoleTreasurer = "ખજાનચી"
    override val trustSetupRoleTrustee = "ટ્રસ્ટી"
    override val trustSetupRoleOther = "અન્ય"
    override val trustSetupErrNameGuEnRequired = "ગુજરાતી અને અંગ્રેજી બંને નામ જરૂરી છે."
    override val trustSetupErrInvalidIndianPhone = "માન્ય 10 અંકનો ભારતીય મોબાઇલ નંબર દાખલ કરો."
    override val trustSetupReportAddButton = "અહેવાલ ઉમેરો"
    override val trustSetupReportCreateTitle = "નવો અહેવાલ ઉમેરો"
    override val trustSetupReportEmpty = "હજી કોઈ અહેવાલ નથી."
    override val trustSetupReportPublishedChip = "પ્રકાશિત"
    override val trustSetupReportHiddenChip = "છુપાયેલ"
    override val trustSetupReportPublishButton = "પ્રકાશિત કરો"
    override val trustSetupReportUnpublishButton = "અપ્રકાશિત કરો"
    override val trustSetupReportOpenFileButton = "ફાઇલ ખોલો"
    override val trustSetupReportTitleGu = "શીર્ષક (ગુજરાતી) *"
    override val trustSetupReportTitleEn = "શીર્ષક (અંગ્રેજી) *"
    override val trustSetupReportFyLabel = "નાણાકીય વર્ષ (દા.ત. 2025-26) *"
    override val trustSetupReportTypeLabel = "અહેવાલનો પ્રકાર *"
    override val trustSetupReportFileLabel = "અહેવાલ ફાઇલ (ફરજિયાત) *"
    override val trustSetupReportTypeAudit = "ઓડિટ અહેવાલ"
    override val trustSetupReportTypeAgm = "AGM કાર્યવૃત્તાંત"
    override val trustSetupReportTypeCert = "પ્રમાણપત્ર"
    override val trustSetupReportTypeOther = "અન્ય"
    override val trustSetupErrTitleGuEnRequired = "ગુજરાતી અને અંગ્રેજી બંને શીર્ષક જરૂરી છે."
    override val trustSetupErrInvalidFy = "નાણાકીય વર્ષ 2025-26 જેવા ફોર્મેટમાં હોવું જોઈએ."
    override val trustSetupErrReportFileRequired = "કૃપા કરીને અહેવાલની ફાઇલ અપલોડ કરો."
    override val trustSetupEduFundNotSetUp = "શિક્ષણ ફંડ હજી સેટ અપ થયું નથી."
    override val trustSetupEduPaymentTitle = "ચુકવણીની વિગતો"
    override val trustSetupEduUpiId = "UPI ID"
    override val trustSetupEduUpiPayee = "UPI પ્રાપ્તકર્તા નામ"
    override val trustSetupEduBankName = "બેંકનું નામ"
    override val trustSetupEduAccountName = "ખાતાનું નામ"
    override val trustSetupEduAccountNo = "ખાતા નંબર"
    override val trustSetupEduIfsc = "IFSC કોડ"
    override val trustSetupEduInstructionsGu = "સૂચનાઓ (ગુજરાતી)"
    override val trustSetupEduInstructionsEn = "સૂચનાઓ (અંગ્રેજી)"
    override val trustSetupEduQrLabel = "UPI QR છબી (વૈકલ્પિક)"
    override val trustSetupEduQrUploaded = "QR છબી અપલોડ થયેલ છે"
    override val trustSetupEduBasicsTitle = "ફંડની મૂળભૂત વિગતો"
    override val trustSetupEduAnnualTarget = "વાર્ષિક લક્ષ્ય (₹)"
    override val trustSetupEduDescGu = "વિગત (ગુજરાતી)"
    override val trustSetupEduDescEn = "વિગત (અંગ્રેજી)"
    override val trustSetupEduImpactTitle = "અસર નોંધ"
    override val trustSetupEduStudentsOutsideLabel = "એપની બહાર મદદ પામેલા વિદ્યાર્થીઓ"
    override val trustSetupErrInvalidIfsc = "IFSC કોડ માન્ય નથી (દા.ત. SBIN0001234)."
    override val trustSetupErrInvalidUpi = "UPI ID માન્ય નથી (દા.ત. trust@sbi)."
    override val trustSetupErrInvalidAmount = "માન્ય રકમ દાખલ કરો."
    override val trustSetupErrInvalidWholeNumber = "0 અથવા તેનાથી મોટી પૂર્ણ સંખ્યા દાખલ કરો."
    override val trustSetupAidOpenSwitch = "અરજીઓ ખુલ્લી છે"
    override val trustSetupAidMaxAmountLabel = "અરજી દીઠ મહત્તમ રકમ (₹)"
    override val trustSetupAidGuidelinesGu = "માર્ગદર્શિકા (ગુજરાતી)"
    override val trustSetupAidGuidelinesEn = "માર્ગદર્શિકા (અંગ્રેજી)"
    override val trustSetupErrMaxAmountMin1 = "મહત્તમ રકમ ઓછામાં ઓછી ₹1 હોવી જોઈએ."
    override val trustSetupOfficersNote = "ઓછામાં ઓછા બે અલગ અધિકારીઓ રાખો: એક નોંધ કરે અને બીજો મંજૂરી આપે, કારણ કે કોઈ પોતાની નોંધ મંજૂર કરી શકતું નથી."
    override val trustSetupOfficersEmpty = "હજી કોઈ અધિકારી નિયુક્ત નથી."
    override val trustSetupOfficerCanRecord = "નોંધ કરી શકે"
    override val trustSetupOfficerCanApprove = "મંજૂરી આપી શકે"
    override val trustSetupOfficerPrivateData = "ખાનગી માહિતી"
    override val trustSetupOfficerRemoveAll = "બધું દૂર કરો"
    override val trustSetupOfficerRemoveTitle = "અધિકારી પરવાનગીઓ દૂર કરવી?"
    override val trustSetupOfficerRemoveMessage = "શું તમે આ અધિકારીની બધી ટ્રસ્ટ પરવાનગીઓ દૂર કરવા માંગો છો?"
    override val trustSetupOfficerSearchTitle = "નવા અધિકારી ઉમેરો"
    override val trustSetupOfficerSearchPlaceholder = "નામ અથવા સભ્ય કોડથી શોધો..."
    override val trustSetupOfficerSearchHint = "શોધવા માટે ઓછામાં ઓછા 2 અક્ષર લખો."
    override val trustSetupOfficerSearchEmpty = "કોઈ ખાતું મળ્યું નથી."
    override val trustSetupOfficerRoleTreasurer = "ખજાનચી"
    override val trustSetupOfficerRoleApprover = "મંજૂરીકર્તા"
    // Phase 18 Part B: Donation Receipts
    override val trustReceiptButton = "રસીદ"
    override val trustReceiptTitle = "દાન રસીદ"
    override val trustReceiptNoLabel = "રસીદ નં."
    override val trustReceiptDonorNameLabel = "દાતાનું નામ"
    override val trustReceiptDonorPanLabel = "દાતાનો PAN"
    override val trustReceiptFundNameLabel = "ફંડનું નામ"
    override val trustReceiptAmountLabel = "રકમ"
    override val trustReceiptPaidOnLabel = "ચુકવણી તારીખ"
    override val trustReceiptUtrLabel = "UTR"
    override val trustReceipt80gFormat = "આ ટ્રસ્ટ કલમ 80G હેઠળ નોંધાયેલ છે, નં. %s"
    override val trustReceiptFooter = "આ કમ્પ્યુટર દ્વારા બનાવેલી રસીદ છે."
    override val trustReceiptSharePdfButton = "PDF તરીકે શેર કરો"
    override val trustReceiptGeneratingPdf = "PDF બનાવી રહ્યું છે..."
    // PWA v1.6.9 Parity — Prompt 1: My Businesses, Taxonomy Form & Business Media Uploads
    override val commonCancel = "રદ કરો"
    override val commonClose = "બંધ કરો"
    override val photoUploading = "અપલોડ થઈ રહ્યું છે..."
    override val photoErrSignInRequired = "કૃપા કરીને ફરીથી સાઇન ઇન કરો"
    override val myBusinessesTitle = "મારા વ્યવસાયો"
    override val myBusinessesSubtitle = "તમારા લિસ્ટિંગ, ફેરફાર અને ઇતિહાસ મેનેજ કરો"
    override val myBusinessesAddButton = "વ્યવસાય ઉમેરો"
    override val myBusinessesRefreshCd = "રિફ્રેશ કરો"
    override val myBusinessesEmpty = "તમે હજુ સુધી કોઈ વ્યવસાય ઉમેર્યો નથી"
    override val myBusinessesStatusPending = "મંજૂરીની રાહમાં"
    override val myBusinessesStatusLive = "પ્રકાશિત"
    override val myBusinessesStatusRejected = "નકારાયેલ"
    override val myBusinessesStatusArchived = "આર્કાઇવ કરેલ"
    override val myBusinessesEditAwaitingPill = "ફેરફાર મંજૂરીની રાહમાં"
    override val myBusinessesRejectionReasonLabel = "કારણ"
    override val myBusinessesNewMediaCaption = "મંજૂરી પછી નવા ફોટા દેખાશે"
    override val myBusinessesEditButton = "ફેરફાર કરો"
    override val myBusinessesHistoryButton = "ઇતિહાસ"
    override val myBusinessesHistoryEmpty = "હજુ કોઈ ઇતિહાસ નોંધાયેલ નથી"
    override val myBusinessesDeleteButton = "દૂર કરો"
    override val myBusinessesDeleteTitle = "વ્યવસાય દૂર કરવો?"
    override fun myBusinessesDeleteMessage(name: String) =
        "\"$name\" ને આર્કાઇવ કરવું છે? તે ડિરેક્ટરીમાં દેખાશે નહીં."
    override val myBusinessesEditSubmittedBanner =
        "તમારા ફેરફારો એડમિન મંજૂરી માટે મોકલવામાં આવ્યા છે. મંજૂરી મળ્યા પછી નવો લોગો, ફોટા અને વિગતો લાઇવ થશે."
    override val businessFormActivitiesLabel = "વ્યવસાયની પ્રવૃત્તિઓ (લાગુ પડતી બધી પસંદ કરો)"
    override val businessErrActivitiesRequired = "ઓછામાં ઓછી એક પ્રવૃત્તિ પસંદ કરો"
    override val businessFormExistingSuffix = "હાલનું"
    override val businessFormSubCategoryOther = "અન્ય"
    override val businessFormSubCategoryOtherHint = "પેટા-શ્રેણી લખો"
    override val businessFormWorkLocationLabel = "કામનું સ્થળ"
    override val businessFormLogoLabel = "લોગો"
    override val businessFormChooseLogo = "લોગો પસંદ કરો"
    override val businessFormRemoveMedia = "દૂર કરો"
    override val businessFormPhotosLabel = "ફોટા"
    override val businessFormAddPhotos = "ફોટા ઉમેરો"
    override val businessErrMaxPhotos = "મહત્તમ 5 ફોટા"

    // Member own profile photo & Account profile (Prompt 2 Part 1)
    override val accountProfilePhotoButton = "પ્રોફાઇલ ફોટો"
    override val accountProfilePhotoHint = "JPEG, PNG અથવા WebP, મહત્તમ 5 MB"
    override val accountNoLinkedPerson = "આ ખાતા સાથે કોઈ ચકાસાયેલ વ્યક્તિનો રેકોર્ડ લિંક નથી."
    override val accountCorrectionRequestNote = "આ વિગતો બદલવા માટે સુધારા વિનંતી મોકલો."
    override val accountRemovePhotoTitle = "પ્રોફાઇલ ફોટો દૂર કરવો?"
    override val accountRemovePhotoMessage = "તમારો પ્રોફાઇલ ફોટો તમારા ખાતા અને ડિરેક્ટરી પ્રોફાઇલમાંથી દૂર થશે."
    override val accountFieldPersonId = "વ્યક્તિ ID"
    override val accountFieldName = "નામ"
    override val accountFieldFatherName = "પિતાનું નામ"
    override val accountFieldSubCaste = "પેટા-જ્ઞાતિ"
    override val accountFieldFamilyId = "કુટુંબ ID"
    override val accountFieldMobiles = "મોબાઇલ નંબર"
    override val accountFieldAddress = "સરનામું"
    override val accountFieldArea = "વિસ્તાર"
    override val accountFieldCityVillage = "શહેર / ગામ"
    override val accountFieldLoginId = "લૉગિન ID"

    // Event, Trust & Synnera image uploads (Prompt 2 Part 2)
    override val eventFormChooseCoverImage = "કવર ફોટો પસંદ કરો"
    override val trustSetupUploadImageButton = "ફોટો અપલોડ કરો"
    override val synneraUploadImageButton = "ફોટો અપલોડ કરો"
    override val synneraPasteImageUrlHint = "અથવા સીધી https:// ઇમેજ URL પેસ્ટ કરો"

    // Business moderation parity, City moderators & Save bookmark (Prompt 3)
    override val adminBusinessOwnerChangesBanner =
        "માલિકે મંજૂરી માટે ફેરફારો મોકલ્યા છે. તમે મંજૂર ન કરો ત્યાં સુધી જાહેર લિસ્ટિંગ યથાવત રહેશે."
    override val adminBusinessApproveOwnerChanges = "માલિકના ફેરફારો મંજૂર કરો"
    override val adminBusinessApproveOwnerEditDialogTitle = "માલિકના ફેરફારો મંજૂર કરવા?"
    override val adminBusinessApproveOwnerEditDialogMessage =
        "મોકલેલા ફેરફારો તરત જ જાહેર વ્યવસાય લિસ્ટિંગ પર લાઇવ થઈ જશે."
    override val adminBusinessOwnerChangesApproved = "માલિકના ફેરફારો મંજૂર થઈને પ્રકાશિત થયા."
    override val adminBusinessRejectOwnerChanges = "ફેરફારો નકારો"
    override val adminBusinessRejectOwnerEditDialogTitle = "માલિકના ફેરફારો નકારવા?"
    override val adminBusinessRejectOwnerEditDialogMessage =
        "મંજૂર થયેલું લાઇવ લિસ્ટિંગ જાહેર અને યથાવત રહેશે. નકારવાનું કારણ માલિકને દેખાશે."
    override val adminBusinessOwnerChangesRejected = "માલિકના ફેરફારો નકારવામાં આવ્યા. લાઇવ લિસ્ટિંગ યથાવત છે."
    override val adminBusinessChangedFieldsTitle = "મોકલેલા ફેરફારો"
    override val adminBusinessMediaRemoved = "દૂર કરેલ"
    override val adminTileCityModerators = "શહેર મોડરેટર્સ"
    override val adminTileCityModeratorsSubtitle = "વ્યવસાય મંજૂરી માટે સબ-એડમિનને શહેર સોંપો"
    override val cityModeratorsTitle = "શહેર મોડરેટર્સ"
    override val cityModeratorsAddButton = "મોડરેટર ઉમેરો"
    override val cityModeratorsAddTitle = "શહેર મોડરેટર સોંપો"
    override val cityModeratorsEmpty = "હજી કોઈ શહેર મોડરેટર સોંપેલ નથી."
    override val cityModeratorsPickSubAdminLabel = "સબ-એડમિન પસંદ કરો *"
    override val cityModeratorsSearchSubAdminHint = "સબ-એડમિન શોધો..."
    override val cityModeratorsNoSubAdmins = "કોઈ સબ-એડમિન મળ્યો નથી."
    override val cityModeratorsCityLabel = "શહેર *"
    override val cityModeratorsCityHint = "દા.ત. અમદાવાદ અથવા ahmedabad"
    override val cityModeratorsErrSubAdminRequired = "કૃપા કરીને સબ-એડમિન પસંદ કરો."
    override val cityModeratorsErrCityRequired = "કૃપા કરીને શહેરનું નામ દાખલ કરો."
    override val cityModeratorsSavedBanner = "શહેર મોડરેટર સોંપણી સાચવાઈ ગઈ."
    override val cityModeratorsDeleteTitle = "સોંપણી દૂર કરવી?"
    override fun cityModeratorsDeleteMessage(name: String, city: String) =
        "\"$name\" માટે \"$city\" શહેરની મોડરેટર સોંપણી દૂર કરવી?"
    override val cityModeratorsDeleteButton = "દૂર કરો"
    override val cityModeratorsDeletedBanner = "શહેર મોડરેટર સોંપણી દૂર થઈ."
    override val businessDetailSaveCd = "વ્યવસાય સાચવો"
    override val businessDetailUnsaveCd = "સાચવેલ વ્યવસાય દૂર કરો"

    // Push notifications (FCM)
    override val pushPermissionRationaleTitle = "નોટિફિકેશન ચાલુ કરો"
    override val pushPermissionRationaleMessage =
        "નવા કાર્યક્રમો, રિમાઇન્ડર અને મહત્વપૂર્ણ સમાજ અપડેટ્સ સમયસર મેળવવા માટે નોટિફિકેશનની મંજૂરી આપો."
    override val pushPermissionAllowButton = "મંજૂરી આપો"
    override val pushPermissionNotNowButton = "અત્યારે નહીં"
    override val pushSectionTitle = "નોટિફિકેશન"
    override val pushMasterToggleTitle = "પુશ નોટિફિકેશન"
    override val pushMasterToggleSubtitle = "આ ઉપકરણ પર સમાજના અપડેટ્સ મેળવો"
    override val pushTypeEventReminder = "કાર્યક્રમ રિમાઇન્ડર"
    override val pushTypeEventPublished = "નવા કાર્યક્રમો"
    override val pushTypeEventUpdatedCritical = "મહત્વપૂર્ણ કાર્યક્રમ ફેરફારો"
    override val pushTypeEventInvitation = "આમંત્રણો"
    override val pushTypeEventCoOrganizer = "સહ-આયોજક વિનંતીઓ"
    override val pushCancelledAlwaysOnNote = "કાર્યક્રમ રદ થવાની સૂચનાઓ હંમેશા ચાલુ રહે છે."
    override val errorLoginOriginNotAllowed =
        "સર્વર રૂપરેખાંકન સમસ્યા છે. કૃપા કરીને સિસ્ટમ એડમિનનો સંપર્ક કરો."
    // Step 1 V1.9.1 auth & password management
    override val sessionEndedBannerMessage = "તમારું સત્ર સમાપ્ત થઈ ગયું છે."
    override val sessionEndedSignInAction = "લૉગિન કરો"
    override val dismissCd = "બંધ કરો"
    override val errorLoginGeneric = "લૉગિન માહિતી ખોટી છે અથવા લૉગિન થઈ શક્યું નથી. કૃપા કરીને ફરી પ્રયાસ કરો."
    override val memberForgotPasswordHint = "પાસવર્ડ ભૂલી ગયા છો? તમારો પાસવર્ડ રીસેટ કરવા માટે તમારા એડમિનને પૂછો."
    override val forgotPasswordButton = "પાસવર્ડ ભૂલી ગયા છો?"
    override val forgotPasswordDialogTitle = "પાસવર્ડ રીસેટ કરો"
    override val forgotPasswordDialogSubtitle = "તમારું એડમિન ઇમેઇલ દાખલ કરો. જો ખાતું ઉપલબ્ધ હશે તો રીસેટ લિંક મોકલવામાં આવશે."
    override val forgotPasswordSendButton = "રીસેટ લિંક મોકલો"
    override val forgotPasswordSendingLabel = "મોકલી રહ્યા છીએ..."
    override val forgotPasswordNeutralSuccess = "જો તે ઇમેઇલ માટે એડમિન ખાતું અસ્તિત્વમાં હશે, તો પાસવર્ડ રીસેટ લિંક મોકલવામાં આવી છે."
    override val setNewPasswordTitle = "નવો પાસવર્ડ સેટ કરો"
    override val setNewPasswordSubtitle = "તમારા ખાતા માટે મજબૂત નવો પાસવર્ડ પસંદ કરો."
    override val currentPasswordLabel = "વર્તમાન પાસવર્ડ"
    override val newPasswordLabel = "નવો પાસવર્ડ"
    override val confirmNewPasswordLabel = "નવો પાસવર્ડ ફરી દાખલ કરો"
    override val passwordPolicyHint = "પાસવર્ડ ૧૦ થી ૧૨૮ અક્ષરોનો હોવો જોઈએ."
    override val setNewPasswordSubmit = "નવો પાસવર્ડ સાચવો"
    override val setNewPasswordSaving = "સાચવી રહ્યા છીએ..."
    override val setNewPasswordSuccess = "તમારો પાસવર્ડ સફળતાપૂર્વક અપડેટ થઈ ગયો છે."
    override val setNewPasswordErrorGeneric = "પાસવર્ડ અપડેટ થઈ શક્યો નથી. કૃપા કરીને ફરી પ્રયાસ કરો."
    override val errorPasswordLengthRange = "પાસવર્ડ ૧૦ થી ૧૨૮ અક્ષરોની વચ્ચે હોવો જોઈએ."
    override val errorPasswordMismatch = "નવો પાસવર્ડ અને પુષ્ટિ પાસવર્ડ મેળ ખાતા નથી."
    override val errorCurrentPasswordRequired = "કૃપા કરીને તમારો વર્તમાન પાસવર્ડ દાખલ કરો."
    override val moreMenuChangePassword = "પાસવર્ડ બદલો"
    override val moreMenuChangePasswordSubtitle = "તમારા ખાતાનો પાસવર્ડ અપડેટ કરો"
    override val changePasswordTitle = "પાસવર્ડ બદલો"
    override val changePasswordSubtitle = "પહેલા તમારો વર્તમાન પાસવર્ડ દાખલ કરો અને પછી નવો પાસવર્ડ પસંદ કરો."
    override val changePasswordSubmit = "પાસવર્ડ અપડેટ કરો"
    override val changePasswordSaving = "અપડેટ થઈ રહ્યું છે..."
    override val changePasswordSuccess = "પાસવર્ડ સફળતાપૂર્વક બદલાઈ ગયો છે."
    override val changePasswordErrorGeneric = "પાસવર્ડ બદલી શકાયો નથી. કૃપા કરીને તમારો વર્તમાન પાસવર્ડ ચકાસો અને ફરી પ્રયાસ કરો."
    override val recoveryLinkInvalidError = "આ પાસવર્ડ રીસેટ લિંક અમાન્ય છે અથવા સમાપ્ત થઈ ગઈ છે."
    // Step 2 V1.10.2 navigation, share, deep links & image viewer
    override val tabSynnera = "સિનેરા"
    override val tabDashboard = "ડેશબોર્ડ"
    override val moreGroupCommunity = "સમાજ"
    override val moreGroupMyTools = "મારા સાધનો"
    override val moreGroupPreferences = "પસંદગીઓ"
    override val moreMenuEvents = "કાર્યક્રમો"
    override val moreMenuEventsSubtitle = "સમાજના કાર્યક્રમો અને RSVP જુઓ"
    override val moreMenuFamilyTree = "કુટુંબ વૃક્ષ"
    override val moreMenuFamilyTreeSubtitle = "તમારું કુટુંબ વૃક્ષ જુઓ"
    override val moreMenuCorrections = "સુધારા વિનંતીઓ"
    override val moreMenuCorrectionsSubtitle = "કુટુંબ સુધારા અને સંબંધ સૂચનો તપાસો"
    override val moreMenuSynneraAdmin = "સિનેરા એડમિન"
    override val moreMenuSynneraAdminSubtitle = "સિનેરા હબ, જાહેરાતો અને સામગ્રી સંચાલન"
    override val moreMenuSettings = "સેટિંગ્સ"
    override val moreMenuSettingsSubtitle = "એપ અને સમાજના વૈશ્વિક સેટિંગ્સ"
    override val sharedLinkUnavailable = "આ શેર કરેલી લિંક ઉપલબ્ધ નથી."
    override val shareFromAppFooter = "અજમેરી સમાજ એપમાંથી શેર કર્યું"
    override val imageViewerCloseCd = "છબી બંધ કરો"
    override val imageViewerTitle = "છબી"
    // Step 3 Synnera native hub UI labels
    override val synneraSectionAbout = "અમારા વિશે"
    override val synneraSectionProducts = "પ્રોડક્ટ્સ"
    override val synneraSectionEducation = "ઉત્પાદન અને ક્ષમતા"
    override val synneraSectionDesigns = "ડિઝાઇન્સ"
    override val synneraSectionOffers = "ઓફર્સ"
    override val synneraSectionBrochures = "બ્રોશર્સ"
    override val synneraSectionContact = "સંપર્ક"
    override val synneraProductAllProducts = "બધી પ્રોડક્ટ્સ"
    override val synneraProductMoreOnWebsite = "સિનેરા વેબસાઇટ પર વધુ જુઓ"
    override val synneraProductFeaturesTitle = "મુખ્ય વિશેષતાઓ"
    override val synneraEducationManufacturingFallback = "ઉત્પાદન પ્રક્રિયા"
    override val synneraEducationCapabilitiesFallback = "અમારી ક્ષમતાઓ"

    // Step 4: Events family picker & digital invitation card
    override val eventFamilyPickerSearchHint = "નામ અથવા પરિવાર કોડથી શોધો..."
    override val eventFamilyPickerAllSubCastes = "બધી પેટા-જ્ઞાતિ"
    override val eventFamilyPickerAllVillages = "બધા ગામ/શહેર"
    override val eventFamilyPickerShowMore = "વધુ બતાવો"
    override val eventFamilyPickerSelectedCountFormat = "%d પરિવાર પસંદ"
    override val eventFamilyPickerDone = "પૂર્ણ"
    override val eventRsvpNoteCounterFormat = "%d/200"
    override val eventInvitationAction = "આમંત્રણ કાર્ડ"
    override val eventInvitationTitle = "ડિજિટલ આમંત્રણ કાર્ડ"
    override val eventInvitationLanguageLabel = "કાર્ડની ભાષા"
    override val eventInvitationTemplateLabel = "ડિઝાઇન પસંદ કરો"
    override val eventInvitationSuggestedBadge = "સૂચવેલ"
    override val eventInvitationHostLabel = "આમંત્રક / પરિવારનું નામ"
    override val eventInvitationHostHint = "આમંત્રકનું નામ લખો"
    override val eventInvitationGreetingLabel = "અભિવાદન સંદેશ"
    override val eventInvitationHijriToggle = "આશરે હિજરી તારીખ બતાવો"
    override val eventInvitationHijriLabel = "હિજરી તારીખ (આશરે)"
    override val eventInvitationShareButton = "કાર્ડ શેર કરો"
    override val eventInvitationSaveButton = "ફોનમાં સાચવો"
    override val eventInvitationSavedFeedback = "આમંત્રણ કાર્ડ ફોનમાં સાચવાયું છે."
    override val eventInvitationErrorFeedback = "કાર્ડ સાચવી અથવા શેર કરી શકાયું નથી."
    override val eventInvitationRenderingLabel = "કાર્ડ તૈયાર થઈ રહ્યું છે..."
    override val eventInvitationPreviewCd = "આમંત્રણ કાર્ડ પૂર્વાવલોકન"
    override val eventInvitationNoUploadHint = "આ કાર્ડ ફક્ત તમારા ફોનમાં જ બને છે અને ક્યાંય અપલોડ થતું નથી."

    // Step 6A: Dashboard total_persons, Archive accounts lifecycle tab, Sub-Admin password management
    override val adminStatTotalPersons = "કુલ વ્યક્તિઓ"
    override val archiveTabMemberAccounts = "સભ્ય ખાતા / સબ-એડમિન"
    override val archiveAccountsEmptyTitle = "કોઈ આર્કાઇવ કરેલા ખાતા નથી"
    override val archiveAccountsEmptyMessage = "આર્કાઇવ કરેલા સભ્ય ખાતા અથવા દૂર કરેલી સબ-એડમિન ભૂમિકાઓ અહીં દેખાશે."
    override val archiveAccountsArchiveButton = "ખાતું / ભૂમિકા આર્કાઇવ કરો"
    override val archiveAccountsPickerTitle = "આર્કાઇવ કરવા માટે ખાતું પસંદ કરો"
    override val archiveAccountsPickerSubtitle = "સભ્ય ખાતું આર્કાઇવ થશે અથવા સબ-એડમિન ભૂમિકા દૂર થશે."
    override val archiveAccountsPickerEmpty = "કોઈ સક્રિય સભ્ય અથવા સબ-એડમિન ખાતા મળ્યા નથી."
    override val archiveAccountsKindMember = "સભ્ય ખાતું"
    override val archiveAccountsKindSubAdmin = "સબ-એડમિન ભૂમિકા"
    override val archiveAccountsSavedAssignmentsFormat = "%d સોંપણીઓ સાચવેલી"
    override val archiveAccountsActionArchive = "આર્કાઇવ કરો"
    override val archiveAccountsActionRemoveRole = "ભૂમિકા દૂર કરો"
    override val archiveAccountsActionRestore = "પુનઃસ્થાપિત કરો"
    override val archiveAccountsActionPurge = "કાયમ કાઢી નાખો"
    override val archiveAccountsConfirmArchiveMemberTitle = "સભ્ય ખાતું આર્કાઇવ કરશો?"
    override val archiveAccountsConfirmArchiveMemberMessage = "આ સભ્ય ખાતું આર્કાઇવ કરવાથી તેમનું લૉગિન બંધ થઈ જશે, પરંતુ ડિરેક્ટરીનો બધો ડેટા સુરક્ષિત રહેશે."
    override val archiveAccountsConfirmRemoveSubAdminTitle = "સબ-એડમિન ભૂમિકા દૂર કરશો?"
    override val archiveAccountsConfirmRemoveSubAdminMessage = "સબ-એડમિન ભૂમિકા દૂર કરવાથી વ્યક્તિ સામાન્ય સભ્ય તરીકે ચાલુ રહેશે અને તેમની સોંપણીઓ પુનઃસ્થાપિત કરવા માટે સાચવવામાં આવશે."
    override val archiveAccountsConfirmRestoreTitle = "ખાતું પુનઃસ્થાપિત કરશો?"
    override val archiveAccountsConfirmRestoreMemberMessage = "આ સભ્ય ખાતાનું લૉગિન ફરીથી સક્રિય થશે."
    override val archiveAccountsConfirmRestoreSubAdminMessage = "આ સબ-એડમિન ભૂમિકા અને સાચવેલી સોંપણીઓ પુનઃસ્થાપિત થશે."
    override val archiveAccountsConfirmPurgeTitle = "કાયમ માટે કાઢી નાખશો?"
    override val archiveAccountsConfirmPurgeMemberMessage = "આ સભ્ય આર્કાઇવ કાયમ માટે કાઢી નાખવાથી ફક્ત લૉગિન અને પ્રોફાઇલ દૂર થશે. ડિરેક્ટરીનો બધો ડેટા સુરક્ષિત રહેશે."
    override val archiveAccountsConfirmPurgeSubAdminMessage = "આ સબ-એડમિન ભૂમિકા આર્કાઇવ કાયમ માટે કાઢી નાખવાથી ફક્ત આર્કાઇવ રેકોર્ડ બંધ થશે. સભ્ય ખાતું અને ડિરેક્ટરી ડેટા કાઢી નાખવામાં નહીં આવે."
    override val archiveAccountsArchivedBanner = "આર્કાઇવ પ્રક્રિયા પૂર્ણ થઈ."
    override val archiveAccountsRestoredBanner = "ખાતું / ભૂમિકા પુનઃસ્થાપિત થઈ."
    override val archiveAccountsPurgedBanner = "આર્કાઇવ રેકોર્ડ કાયમ માટે દૂર થયો."
    override val archiveAccountsServerCodeFormat = "કોડ: %s"
    override val archiveAccountsSelfHint = "તમે તમારું પોતાનું ખાતું આર્કાઇવ કરી શકતા નથી."

    override val moreMenuMemberPasswords = "સભ્ય પાસવર્ડ સંચાલન"
    override val moreMenuMemberPasswordsSubtitle = "તમારા કાર્યક્ષેત્રના સભ્યોના પાસવર્ડ રીસેટ કરો"
    override val subAdminPwdScreenTitle = "સભ્ય પાસવર્ડ સંચાલન"
    override val subAdminPwdSearchHint = "નામ, લૉગિન આઈડી અથવા કોડથી શોધો..."
    override val subAdminPwdEmptyTitle = "કોઈ સભ્ય મળ્યા નથી"
    override val subAdminPwdEmptyMessage = "તમારા કાર્યક્ષેત્રમાં પાસવર્ડ રીસેટ માટે કોઈ સભ્ય ખાતા ઉપલબ્ધ નથી."
    override val subAdminPwdResetAction = "પાસવર્ડ રીસેટ કરો"
    override val subAdminPwdDialogTitle = "સભ્યનો પાસવર્ડ રીસેટ કરો"
    override val subAdminPwdModeManual = "મેન્યુઅલ પાસવર્ડ"
    override val subAdminPwdModeGenerate = "સર્વર દ્વારા બનાવેલો"
    override val subAdminPwdGenerateHint = "સર્વર એક સુરક્ષિત પાસવર્ડ બનાવશે અને અહીં ફક્ત એક જ વાર બતાવશે."
    override val subAdminPwdMinLengthHint = "ઓછામાં ઓછા 10 અક્ષરો જરૂરી છે."
    override val subAdminPwdSubmitButton = "રીસેટ કરો"
    override val subAdminPwdRevealTitle = "નવો પાસવર્ડ (ફક્ત એક જ વાર)"
    override val subAdminPwdRevealWarning = "આ પાસવર્ડ ફક્ત એક જ વાર બતાવવામાં આવે છે. બંધ કરતા પહેલા કૉપી કરીને સભ્યને સુરક્ષિત રીતે આપો."
    override val subAdminPwdRevealSecureNote = "સુરક્ષા માટે આ સંવાદ દરમિયાન સ્ક્રીનશૉટ બ્લૉક છે."
    override val subAdminPwdCopyButton = "કૉપી કરો"
    override val subAdminPwdCopiedMessage = "પાસવર્ડ કૉપી થયો."
    override val subAdminPwdDoneButton = "બંધ કરો"
    override val subAdminPwdResetSuccessBanner = "પાસવર્ડ સફળતાપૂર્વક રીસેટ થયો."

    // Step 6B: Family -> Tree picker & CSV Bulk Import
    override val familyTreePickerTitle = "કોનું કુટુંબ વૃક્ષ?"
    override val familyTreePickerSubtitle = "વૃક્ષ જોવા માટે આ કુટુંબની વ્યક્તિ પસંદ કરો."
    override val familyTreeEmptyPeopleMessage = "આ કુટુંબ સાથે હજુ કોઈ દૃશ્યમાન વ્યક્તિ જોડાયેલ નથી. પહેલા મુખ્ય સભ્યને વ્યક્તિ તરીકે ઉમેરો."
    override val familyTreeMarkerHead = "મુખ્ય"
    override val familyTreeMarkerDeceased = "સ્વર્ગસ્થ"
    override val familyTreeLoadingPeople = "કુટુંબના સભ્યો લોડ થઈ રહ્યા છે..."

    override val adminTileBulkImport = "બલ્ક ઇમ્પોર્ટ (CSV)"
    override val adminTileBulkImportSubtitle = "CSV ફાઇલમાંથી એકસાથે અનેક કુટુંબ રેકોર્ડ ઉમેરો"
    override val bulkImportScreenTitle = "બલ્ક ઇમ્પોર્ટ"
    override val bulkImportPickCsvButton = "CSV ફાઇલ પસંદ કરો"
    override val bulkImportFormatNote = "એપને હળવી રાખવા માટે હાલમાં CSV ફોર્મેટ સપોર્ટેડ છે (XLSX નથી). Excel માંથી \"Save as CSV (UTF-8)\" કરીને પસંદ કરો."
    override val bulkImportColumnsHint = "કૉલમ: head_name_gu, head_name_en, father_name_gu, father_name_en, sub_caste_gu, sub_caste_en, village_city_gu, village_city_en, area_gu, area_en, address_gu, address_en, home_map_url, mobile_number"
    override val bulkImportSummaryFormat = "કુલ %d હરોળ"
    override val bulkImportValidChipFormat = "માન્ય: %d"
    override val bulkImportInvalidChipFormat = "અમાન્ય: %d"
    override val bulkImportDuplicateWarningFormat = "ડુપ્લિકેટ ચેતવણી: %d"
    override val bulkImportRowNumberFormat = "હરોળ %d"
    override val bulkImportConfirmDuplicatesLabel = "ડુપ્લિકેટ મળે તો પણ ઇમ્પોર્ટ કરવાની પુષ્ટિ કરો"
    override val bulkImportSubmitButtonFormat = "%d માન્ય રેકોર્ડ ઇમ્પોર્ટ કરો"
    override val bulkImportConfirmTitle = "બલ્ક ઇમ્પોર્ટની પુષ્ટિ કરો"
    override val bulkImportConfirmMessageFormat = "%d માન્ય કુટુંબ રેકોર્ડ સર્વર પર મોકલવામાં આવશે. અમાન્ય હરોળ છોડી દેવામાં આવશે."
    override val bulkImportConfirmAction = "ઇમ્પોર્ટ કરો"
    override val bulkImportResultTitle = "ઇમ્પોર્ટ પરિણામ"
    override val bulkImportResultCreatedFormat = "બનેલા રેકોર્ડ: %d"
    override val bulkImportResultSkippedFormat = "છોડેલા: %d"
    override val bulkImportResultDuplicatesFormat = "ડુપ્લિકેટ: %d"
    override val bulkImportResultFailedFormat = "નિષ્ફળ: %d"
    override val bulkImportEmptyFileError = "પસંદ કરેલી CSV ફાઇલ ખાલી છે અથવા તેમાં ડેટા હરોળ નથી."
    override val bulkImportNoValidRowsError = "ઇમ્પોર્ટ કરવા માટે કોઈ માન્ય હરોળ નથી."
    override val bulkImportReadError = "CSV ફાઇલ વાંચી શકાઈ નથી."
    override val bulkImportResetButton = "બીજી ફાઇલ પસંદ કરો"
    override val bulkImportErrMissingHeadName = "head_name_gu અથવા head_name_en જરૂરી છે."
    override val bulkImportErrInvalidMapUrl = "home_map_url https:// થી શરૂ થવું જોઈએ."
    override val bulkImportErrInvalidMobile = "અમાન્ય મોબાઇલ નંબર."
    override val bulkImportWarnPossibleDuplicate = "આ ફાઇલમાં સંભવિત ડુપ્લિકેટ"

    // Step 7: Community Rules reader & management
    override val communityRulesTitle = "સમાજનું બંધારણ અને નિયમો"
    override val communityRulesSubtitle = "અજમેરી પિંજારા સમાજના નિયમો"
    override val communityRulesMenuSubtitle = "બંધારણ, વિભાગો અને કલમો વાંચો"
    override val communityRulesMembersOnlyNotice = "આ નિયમો માત્ર લૉગિન કરેલા સભ્યો માટે ઉપલબ્ધ છે."
    override val communityRulesLoginButton = "લૉગિન કરો"
    override val communityRulesSearchHint = "નિયમ, વિભાગ અથવા કલમ શોધો..."
    override val communityRulesEmptySearch = "કોઈ નિયમ મળ્યો નથી."
    override val communityRulesEmptyContent = "હાલમાં કોઈ પ્રકાશિત નિયમો ઉપલબ્ધ નથી."
    override val communityRulesClauseCountFormat = "%d કલમો"
    override val communityRulesCopyCd = "નિયમ કૉપિ કરો"
    override val communityRulesCopiedMessage = "કલમ કૉપિ થઈ ગઈ."
    override val communityRulesShareCd = "નિયમો શેર કરો"
    override val communityRulesDisclaimer = "આ નિયમો સુન્ની મુસ્લિમ અજમેરી પિંજારા સમાજના સત્તાવાર બંધારણ અને પ્રકાશિત નિર્ણયો મુજબ દર્શાવવામાં આવે છે. કોઈ પણ સુધારો માત્ર અધિકૃત સંચાલન દ્વારા જ પ્રકાશિત થાય છે."
    override val communityRulesLoading = "નિયમો લોડ થઈ રહ્યા છે..."
    override val communityRulesErrorTitle = "નિયમો લોડ થઈ શક્યા નથી"
    override val communityRulesLangGujarati = "ગુજરાતી"
    override val communityRulesLangEnglish = "English"

    override val adminTileCommunityRules = "સમાજના નિયમો"
    override val adminTileCommunityRulesSubtitle = "વિભાગો, કલમો, દૃશ્યતા અને પરવાનગીઓનું સંચાલન"
    override val rulesAdminTitle = "સમાજના નિયમો સંચાલન"
    override val rulesAdminTabContent = "સામગ્રી"
    override val rulesAdminTabPermissions = "સબ એડમિન પરવાનગીઓ"
    override val rulesAdminTabHistory = "ઇતિહાસ"
    override val rulesAdminVisibilityLabel = "નિયમપુસ્તિકા દૃશ્યતા"
    override val rulesAdminVisibilityEveryone = "બધા માટે"
    override val rulesAdminVisibilityMembers = "માત્ર સભ્યો માટે"
    override val rulesAdminVisibilitySaved = "દૃશ્યતા અપડેટ થઈ ગઈ."
    override val rulesAdminSectionsTitle = "વિભાગો"
    override val rulesAdminClausesTitle = "કલમો"
    override val rulesAdminAddSection = "વિભાગ ઉમેરો"
    override val rulesAdminEditSection = "વિભાગ સુધારો"
    override val rulesAdminAddClause = "કલમ ઉમેરો"
    override val rulesAdminEditClause = "કલમ સુધારો"
    override val rulesAdminArchiveAction = "આર્કાઇવ કરો"
    override val rulesAdminRestoreAction = "પુનઃસ્થાપિત કરો"
    override val rulesAdminStatusPublished = "પ્રકાશિત"
    override val rulesAdminStatusArchived = "આર્કાઇવ"
    override val rulesAdminNoSections = "હજી કોઈ વિભાગ નથી."
    override val rulesAdminSelectSectionHint = "કલમો જોવા માટે ઉપરથી કોઈ વિભાગ પસંદ કરો."
    override val rulesAdminNoClauses = "આ વિભાગમાં હજી કોઈ કલમ નથી."
    override val rulesAdminTitleGuLabel = "શીર્ષક (ગુજરાતી) *"
    override val rulesAdminTitleEnLabel = "શીર્ષક (English) *"
    override val rulesAdminContentGuLabel = "વિગત (ગુજરાતી) *"
    override val rulesAdminContentEnLabel = "વિગત (English) *"
    override val rulesAdminSortOrderLabel = "ક્રમ (Sort order)"
    override val rulesAdminSaveButton = "સાચવો અને પ્રકાશિત કરો"
    override val rulesAdminSectionSaved = "વિભાગ સાચવવામાં આવ્યો અને પ્રકાશિત થયો."
    override val rulesAdminClauseSaved = "કલમ સાચવવામાં આવી અને તરત પ્રકાશિત થઈ."
    override val rulesAdminArchivedSuccess = "આર્કાઇવ કરવામાં આવ્યું."
    override val rulesAdminRestoredSuccess = "પુનઃસ્થાપિત કરી પ્રકાશિત કરવામાં આવ્યું."
    override val rulesAdminValidationTitlesRequired = "ગુજરાતી અને English બંને શીર્ષક જરૂરી છે."
    override val rulesAdminValidationClauseFieldsRequired = "ગુજરાતી અને English બંને શીર્ષક અને વિગત જરૂરી છે."
    override val rulesAdminValidationSortOrderInvalid = "માન્ય પૂર્ણાંક ક્રમ દાખલ કરો."
    override val rulesAdminArchiveConfirmTitle = "આર્કાઇવ કરવું છે?"
    override val rulesAdminArchiveConfirmMessage = "આ વિભાગ/કલમ વાચકોથી છુપાવવામાં આવશે, પરંતુ પછીથી પુનઃસ્થાપિત કરી શકાશે."
    override val rulesAdminRestoreConfirmTitle = "પુનઃસ્થાપિત કરવું છે?"
    override val rulesAdminRestoreConfirmMessage = "આ વિભાગ/કલમ ફરીથી પ્રકાશિત થશે અને નિયમપુસ્તિકામાં દેખાશે."
    override val rulesAdminReadOnlyNote = "સામગ્રી બદલવા માટે 'એક્સેસ' અને 'સીધું પ્રકાશન' બંને પરવાનગીઓ જરૂરી છે."

    override val rulesPermExplanationNote = "નોંધ: 'નિયમ સંચાલન એક્સેસ' અને 'ફેરફારો સીધા પ્રકાશિત કરો' બંને પરવાનગીઓ ચાલુ ન હોય ત્યાં સુધી સબ એડમિન કોઈ સામગ્રી બદલી શકતા નથી."
    override val rulesPermSelectSubAdminLabel = "સબ એડમિન પસંદ કરો"
    override val rulesPermNoSubAdmins = "કોઈ સક્રિય સબ એડમિન મળ્યા નથી."
    override val rulesPermAccess = "નિયમ સંચાલન એક્સેસ"
    override val rulesPermAddSections = "નવા વિભાગો ઉમેરો"
    override val rulesPermEditSections = "વિભાગો સુધારો"
    override val rulesPermDeleteSections = "વિભાગો આર્કાઇવ / પુનઃસ્થાપિત કરો"
    override val rulesPermAddClauses = "નવી કલમો ઉમેરો"
    override val rulesPermEditClauses = "કલમો સુધારો"
    override val rulesPermDeleteClauses = "કલમો આર્કાઇવ / પુનઃસ્થાપિત કરો"
    override val rulesPermReorder = "ક્રમ બદલો (Reorder)"
    override val rulesPermPublish = "ફેરફારો સીધા પ્રકાશિત કરો"
    override val rulesPermViewHistory = "ઇતિહાસ જુઓ"
    override val rulesPermSaveButton = "પરવાનગીઓ સાચવો"
    override val rulesPermRevokeButton = "પરવાનગી રદ કરો"
    override val rulesPermRevokeConfirmTitle = "પરવાનગીઓ રદ કરવી છે?"
    override val rulesPermRevokeConfirmMessage = "આ સબ એડમિનની બધી નિયમ સંચાલન પરવાનગીઓ દૂર થઈ જશે."
    override val rulesPermSavedMessage = "પરવાનગીઓ સાચવવામાં આવી."
    override val rulesPermRevokedMessage = "પરવાનગીઓ રદ કરવામાં આવી."
    override val rulesPermValidationAccessRequired = "અન્ય પરવાનગીઓ આપતી વખતે નિયમ સંચાલન એક્સેસ ચાલુ રાખવું જરૂરી છે."

    override val rulesHistoryRevisionsTitle = "સુધારા ઇતિહાસ (Revisions)"
    override val rulesHistoryAuditLogsTitle = "ઓડિટ લૉગ્સ"
    override val rulesHistoryEmptyRevisions = "હજી કોઈ સુધારા ઇતિહાસ નથી."
    override val rulesHistoryEmptyAuditLogs = "હજી કોઈ ઓડિટ લૉગ નથી."
    override val rulesHistoryRestoreRevisionAction = "આ સંસ્કરણ પુનઃસ્થાપિત કરો"
    override val rulesHistoryRestoreConfirmTitle = "સંસ્કરણ પુનઃસ્થાપિત કરવું છે?"
    override val rulesHistoryRestoreConfirmMessage = "જૂનો ડેટા પુનઃસ્થાપિત કરીને પ્રકાશિત કરવામાં આવશે. વર્તમાન ક્રમ યથાવત રહેશે."
    override val rulesHistoryRevisionRestored = "સંસ્કરણ પુનઃસ્થાપિત કરી પ્રકાશિત કરવામાં આવ્યું."
    override val rulesHistoryChangedByFormat = "ફેરફાર કરનાર: %s"
    override val rulesHistoryEntitySection = "વિભાગ"
    override val rulesHistoryEntityClause = "કલમ"

    // Step 8: Community Group Chat (Gujarati default)
    override val tabChat = "ચર્ચા"
    override val chatScreenTitle = "સમાજ ચર્ચા"
    override val chatChannelAnnouncements = "જાહેરાત"
    override val chatChannelGeneral = "સામાન્ય ચર્ચા"
    override val chatAnnouncementsReadOnlyNote = "આ ચેનલમાં ફક્ત એડમિન જ સંદેશ મોકલી શકે છે."
    override val chatComposerHint = "સંદેશ લખો..."
    override val chatComposerHintEdit = "સંદેશ સુધારો..."
    override val chatSendCd = "સંદેશ મોકલો"
    override val chatAttachImageCd = "ફોટો જોડો"
    override val chatPickGallery = "ગેલેરીમાંથી પસંદ કરો"
    override val chatTakePhoto = "કેમેરાથી ફોટો લો"
    override val chatRecordVoiceCd = "વૉઇસ નોટ રેકોર્ડ કરો"
    override val chatStopRecordingCd = "રેકોર્ડિંગ બંધ કરી મોકલો"
    override val chatCancelRecordingCd = "રેકોર્ડિંગ રદ કરો"
    override val chatVoiceRecordingLabel = "રેકોર્ડિંગ ચાલુ છે"
    override val chatVoiceMaxReached = "વૉઇસ નોટ વધુમાં વધુ 60 સેકન્ડની હોઈ શકે છે."
    override val chatVoicePlayCd = "વૉઇસ નોટ ચલાવો"
    override val chatVoicePauseCd = "વૉઇસ નોટ થોભાવો"
    override val chatVoiceNoteLabel = "વૉઇસ નોટ"
    override val chatImageMessageLabel = "ફોટો"
    override val chatUrgentNoticeLabel = "તાત્કાલિક સૂચના"
    override val chatUrgentNoticeButton = "તાત્કાલિક સૂચના"
    override val chatPinnedStripTitle = "પિન કરેલા સંદેશા"
    override val chatLoadOlderAction = "જૂના સંદેશા જુઓ"
    override val chatEmptyMessages = "હજી કોઈ સંદેશ નથી. વાતચીત શરૂ કરો!"
    override val chatLoadingMessages = "સંદેશા લોડ થઈ રહ્યા છે..."
    override val chatUploadingMedia = "મીડિયા અપલોડ થઈ રહ્યું છે..."
    override val chatConnectionLost = "લાઇવ કનેક્શન તૂટી ગયું છે."
    override val chatReconnectAction = "ફરી જોડાઓ"
    override val chatAdminBadge = "એડમિન"
    override val chatEditedLabel = "સુધારેલ"
    override val chatDeletedPlaceholder = "આ સંદેશ કાઢી નાખવામાં આવ્યો છે."
    override val chatReplyingToLabel = "જવાબ:"
    override val chatEditingLabel = "સંદેશ સુધારી રહ્યા છો"
    override val chatCancelAction = "રદ કરો"
    override val chatSaveAction = "સાચવો"
    override val chatCopyTextAction = "ટેક્સ્ટ કૉપિ કરો"
    override val chatCopiedToast = "કૉપિ થઈ ગયું."
    override val chatReplyAction = "જવાબ આપો"
    override val chatEditAction = "સુધારો"
    override val chatDeleteAction = "કાઢી નાખો"
    override val chatDeleteEveryoneAction = "બધા માટે કાઢી નાખો"
    override val chatReportAction = "ફરિયાદ કરો"
    override val chatPinAction = "પિન કરો"
    override val chatUnpinAction = "અનપિન કરો"
    override val chatMute24hAction = "24 કલાક મ્યૂટ કરો"
    override val chatMute7dAction = "7 દિવસ મ્યૂટ કરો"
    override val chatUnmuteAction = "અનમ્યૂટ કરો"
    override val chatMuteReasonHint = "કારણ (વૈકલ્પિક)"
    override val chatMuteConfirmTitle = "સભ્યને મ્યૂટ કરવું છે?"
    override val chatMutedBannerFormat = "તમે %s સુધી મ્યૂટ છો અને સંદેશ મોકલી શકતા નથી."
    override val chatSlowModeCountdownFormat = "આગળનો સંદેશ %d સેકન્ડ પછી મોકલી શકશો."
    override val chatSlowModeLabel = "સ્લો મોડ"
    override val chatSlowModeOff = "બંધ"
    override val chatSlowModeSecondsFormat = "%d સે."
    override val chatReportDialogTitle = "સંદેશની ફરિયાદ કરો"
    override val chatReportReasonHint = "ફરિયાદનું કારણ લખો"
    override val chatReportSubmitAction = "ફરિયાદ મોકલો"
    override val chatReportSubmittedToast = "ફરિયાદ એડમિનને મોકલવામાં આવી છે."
    override val chatDeleteConfirmTitle = "સંદેશ કાઢી નાખવો છે?"
    override val chatDeleteConfirmMessage = "આ સંદેશ બધા સભ્યો માટે કાઢી નાખેલ દેખાશે અને મીડિયા હટી જશે."
    override val chatModerationTitle = "મોડરેશન"
    override val chatModerationOpenCd = "મોડરેશન પેનલ ખોલો"
    override val chatModerationTabReports = "ફરિયાદો"
    override val chatModerationTabMutes = "મ્યૂટ યાદી"
    override val chatModerationTabSlowMode = "સ્લો મોડ"
    override val chatModerationNoReports = "કોઈ બાકી ફરિયાદ નથી."
    override val chatModerationNoMutes = "હાલમાં કોઈ સભ્ય મ્યૂટ નથી."
    override val chatModerationDismissAction = "રદ કરો"
    override val chatModerationReviewedAction = "તપાસેલ"
    override val chatModerationDeleteMsgAction = "સંદેશ કાઢો"
    override val chatModerationReportReasonPrefix = "કારણ:"
    override val chatModerationMutedUntilFormat = "%s સુધી મ્યૂટ"
    override val chatNoticeCreateTitle = "નવી તાત્કાલિક સૂચના"
    override val chatNoticeEditTitle = "તાત્કાલિક સૂચના સુધારો"
    override val chatNoticeCorrectedBadge = "સુધારેલ"
    override val chatNoticeResolvedBadge = "પૂર્ણ"
    override val chatNoticeExpiredBadge = "સમય સમાપ્ત"
    override val chatNoticeResolveAction = "પૂર્ણ જાહેર કરો"
    override val chatNoticeEditAction = "સૂચના સુધારો"
    override val chatNoticeCallAction = "કૉલ કરો"
    override val chatNoticeOpenMapAction = "નકશો ખોલો"
    override val chatNoticePublishAction = "સૂચના પ્રકાશિત કરો"
    override val chatNoticeCatMayyat = "મૈયત / જનાઝા"
    override val chatNoticeCatZiyarat = "ઝિયારત / ચહેલુમ"
    override val chatNoticeCatMeeting = "સમાજ મીટિંગ"
    override val chatNoticeCatBlood = "તાત્કાલિક રક્તદાન"
    override val chatNoticeSubtypeZiyarat = "ઝિયારત"
    override val chatNoticeSubtypeChehlum = "ચહેલુમ"
    override val chatNoticeDeceasedName = "મરહૂમનું નામ *"
    override val chatNoticeMarhumName = "મરહૂમનું નામ *"
    override val chatNoticeAge = "ઉંમર"
    override val chatNoticeFatherHusbandName = "પિતા / પતિનું નામ"
    override val chatNoticeAreaVillage = "વિસ્તાર / ગામ"
    override val chatNoticeJanazaTime = "જનાઝાનો સમય"
    override val chatNoticeNamazPreset = "નમાઝ સમય"
    override val chatNoticeNamazZohar = "ઝોહર"
    override val chatNoticeNamazAsar = "અસર"
    override val chatNoticeNamazMaghrib = "મગરિબ"
    override val chatNoticeNamazCustom = "અન્ય"
    override val chatNoticeKabrastan = "કબ્રસ્તાન"
    override val chatNoticeHomeAddress = "ઘરનું સરનામું"
    override val chatNoticeEventDate = "તારીખ"
    override val chatNoticeTimeWindow = "સમય"
    override val chatNoticeVenue = "સ્થળ"
    override val chatNoticeMeetingTitle = "મીટિંગનું શીર્ષક *"
    override val chatNoticeAgenda = "એજન્ડા / વિષય"
    override val chatNoticeTargetAudience = "કોના માટે"
    override val chatNoticeAudienceAll = "બધા સભ્યો"
    override val chatNoticeAudienceKarobari = "કારોબારી"
    override val chatNoticeAudienceYouth = "યુવા"
    override val chatNoticeMeetingDate = "મીટિંગની તારીખ"
    override val chatNoticeMeetingTime = "મીટિંગનો સમય"
    override val chatNoticePatientName = "દર્દીનું નામ *"
    override val chatNoticeBloodGroup = "બ્લડ ગ્રુપ *"
    override val chatNoticeHospitalName = "હોસ્પિટલનું નામ"
    override val chatNoticeHospitalCity = "શહેર"
    override val chatNoticeUnitsRequired = "જરૂરી યુનિટ"
    override val chatNoticeNoteGu = "નોંધ (ગુજરાતી)"
    override val chatNoticeNoteEn = "નોંધ (અંગ્રેજી)"
    override val chatNoticeMapUrl = "Google Maps લિંક (https://)"
    override val chatNoticeContactPhone = "સંપર્ક નંબર (હાથથી દાખલ કરો)"
    override val chatNoticeContactLabel = "સંપર્ક વ્યક્તિ / લેબલ"
    override val chatNoticeShowPhoneConsent = "સંપર્ક નંબર જાહેર બતાવવાની સંમતિ છે"
    override val chatNoticeConsentHelper = "ફોન નંબર ક્યારેય ડિરેક્ટરીમાંથી આપમેળે ભરાતો નથી. ફક્ત સંમતિ આપેલ હોય અને સૂચના સક્રિય હોય ત્યારે જ કૉલ બટન દેખાશે."
    override val chatMicRationaleTitle = "માઇક્રોફોન પરવાનગી"
    override val chatMicRationaleMessage = "વૉઇસ નોટ રેકોર્ડ કરવા માટે માઇક્રોફોનની પરવાનગી જરૂરી છે."
    override val chatMicPermissionDenied = "માઇક્રોફોન પરવાનગી નકારાઈ છે. વૉઇસ નોટ રેકોર્ડ કરવા સેટિંગ્સમાંથી પરવાનગી આપો."
    override val chatErrActiveMemberRequired = "ચર્ચા માટે સક્રિય સભ્યપદ જરૂરી છે."
    override val chatErrAccountSuspended = "તમારું ખાતું સ્થગિત છે. તમે સંદેશ મોકલી શકતા નથી."
    override val chatErrMuted = "તમને મ્યૂટ કરવામાં આવ્યા છે અને હાલમાં સંદેશ મોકલી શકતા નથી."
    override val chatErrSlowMode = "સ્લો મોડ ચાલુ છે. કૃપા કરીને થોડી સેકન્ડ રાહ જુઓ."
    override val chatErrEditWindowExpired = "15 મિનિટની સુધારણા મર્યાદા પૂરી થઈ ગઈ છે."
    override val chatErrAdminOnly = "આ ફેરફાર અથવા ચેનલ ફક્ત એડમિન માટે છે."
    override val chatErrOnlyOwnMessages = "તમે ફક્ત તમારા પોતાના સંદેશા સુધારી શકો છો."
    override val chatErrTextOnlyEdit = "ફક્ત ટેક્સ્ટ સંદેશા જ સુધારી શકાય છે."
    override val chatErrImageType = "ફક્ત JPEG, PNG અથવા WebP ફોટો જ પસંદ કરો."
    override val chatErrImageTooLarge = "ફોટો 5 MB કરતાં નાનો હોવો જોઈએ."
    override val chatErrVoiceTooLarge = "વૉઇસ નોટ 1 MB કરતાં નાની હોવી જોઈએ."
    override val chatErrVoiceDuration = "વૉઇસ નોટ 1 થી 60 સેકન્ડની હોવી જોઈએ."
    override val chatErrImageKitUnavailable = "મીડિયા અપલોડ સેવા (ImageKit) હાલમાં ઉપલબ્ધ નથી. થોડી વાર પછી ફરી પ્રયાસ કરો."
    override val chatErrMessageTooLong = "સંદેશ વધુ લાંબો છે (મહત્તમ 2000 અક્ષર)."
    override val chatErrNoticeRequiredFields = "કૃપા કરીને જરૂરી માહિતી ભરો."
    override val chatErrGeneric = "સંદેશ પ્રક્રિયા થઈ શકી નથી. ફરી પ્રયાસ કરો."
    override val chatDefaultMemberName = "સભ્ય"
    override val chatMessageActionsTitle = "સંદેશ વિકલ્પો"
    override val chatDeleteOwnDone = "સંદેશ કાઢી નાખ્યો."
    override val chatActionSuccess = "ફેરફાર સાચવાયો."
    override val chatReactionPickerLabel = "પ્રતિક્રિયા આપો"
    override val headerProfileCd = "પ્રોફાઇલ"
    override val headerProfileMyProfile = "મારી પ્રોફાઇલ"
    override val headerProfileLoginCd = "લૉગિન કરો"
    override val sessionReconnectingLabel = "કનેક્ટ થઈ રહ્યું છે..."
    override val sessionReconnectingRetryButton = "ફરી પ્રયાસ કરો"
    override val sessionReconnectingSignInAgainButton = "ફરીથી લૉગિન કરો"
    override val loginAdminSwitchLink = "એડમિન લૉગિન માટે અહીં ટૅપ કરો"
    override val loginBackToMemberLink = "← સભ્ય લૉગિન પર પાછા જાઓ"
    override val sessionEndedSignedOutElsewhereMessage =
        "તમે લૉગ આઉટ થઈ ગયા છો કારણ કે આ ખાતું બીજા ડિવાઇસ પરથી લૉગ આઉટ થયું છે અથવા સત્ર સમાપ્ત થઈ ગયું છે. કૃપા કરીને ફરી લૉગિન કરો."
    override val accountOpenByDefaultTitle = "બાય ડિફોલ્ટ ખોલો"
    override val accountOpenByDefaultSubtitle = "આ એપમાં અજમેરી કોમ્યુનિટી લિંક્સ આપમેળે ખોલો"
}

object EnglishStrings : AppStrings {
    override val appName = "Ajmeri Community"
    override val appSubtitle = "અજમેરી સમાજ"
    override val languageGujaratiShort = "ગુજરાતી"
    override val languageEnglishShort = "EN"
    override val languageSwitchCd = "Switch language"
    // Auth
    override val loginTitle = "Welcome"
    override val loginSubtitle = "Sign in to access your community account"
    override val loginModeMember = "Member"
    override val loginModeAdmin = "Admin"
    override val memberIdentifierLabel = "Mobile Number or Member ID"
    override val memberIdentifierPlaceholder = "e.g. 9876543210 or AJM-1042"
    override val adminEmailLabel = "Email Address"
    override val adminEmailPlaceholder = "admin@ajmericommunity.org"
    override val passwordLabel = "Password"
    override val passwordPlaceholder = "Enter your password"
    override val showPasswordCd = "Show password"
    override val hidePasswordCd = "Hide password"
    override val signInButton = "Sign In"
    override val signingInLabel = "Signing in..."
    override val checkingSessionLabel = "Checking session..."
    override val signOutCd = "Sign out"
    override val configPlaceholderTitle = "Supabase Configuration Needed"
    override val configPlaceholderMessage = "Set SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets or SupabaseConfig.kt."
    override val errorEmptyIdentifier = "Please enter your mobile number or Member ID."
    override val errorEmptyEmail = "Please enter your email address."
    override val errorInvalidEmail = "Please enter a valid email address."
    override val errorEmptyPassword = "Please enter your password."
    override val errorConfigMissing = "Supabase URL and anon key are still placeholders. Configure them in SupabaseConfig.kt or Secrets."
    override val errorProfileRoleMissing = "Unable to verify your role from the profiles table."
    override val errorLoginFailed = "Sign in failed. Please check your credentials and try again."
    // Roles
    override val roleSuperAdmin = "Super Admin"
    override val roleSubAdmin = "Sub Admin"
    override val roleMember = "Member"
    // Navigation tabs
    override val tabDirectory = "Directory"
    override val tabEvents = "Events"
    override val tabBusiness = "Business"
    override val tabMore = "More"
    // Directory
    override val directoryTitle = "Family Directory"
    override val directorySearchPlaceholder = "Search by name, village, area, or occupation..."
    override val directoryClearSearchCd = "Clear search"
    override val directoryLoadMore = "Load More"
    override val directoryLoading = "Loading families..."
    override val directoryEmptyTitle = "No families found"
    override val directoryEmptyMessage = "Try adjusting your search query to see matching community families."
    override val directoryErrorTitle = "Could not load directory"
    override val directoryRetry = "Retry"
    override val fieldSubCaste = "Sub-caste"
    override val fieldVillage = "Village"
    override val fieldArea = "Area"
    override val fieldOccupation = "Occupation"
    override val fieldMembersCount = "Members"
    // Directory Filters, Sort & View Mode
    override val filterButtonCd = "Filter"
    override val filterSheetTitle = "Filters"
    override val filterAllOption = "All"
    override val filterSubCasteLabel = "Sub-caste"
    override val filterVillageCityLabel = "Village / City"
    override val filterAreaLabel = "Area"
    override val filterAreaPlaceholder = "Enter area"
    override val filterOccupationLabel = "Occupation"
    override val filterOccupationPlaceholder = "Enter occupation"
    override val filterApply = "Apply"
    override val filterClear = "Clear"
    override val filterOptionsLoading = "Loading options..."
    override fun activeFiltersCountLabel(count: Int): String = if (count == 1) "1 filter" else "$count filters"
    override val sortLabel = "Sort"
    override val sortName = "Name (A-Z)"
    override val sortRecent = "Recent"
    override val sortUpdated = "Recently Updated"
    override val sortCity = "Village / City"
    override val sortSubCaste = "Sub-caste"
    override val viewModeCardsCd = "Card view"
    override val viewModeListCd = "Compact list view"
    // Family Profile Screen
    override val profileScreenTitle = "Family Profile"
    override val profileBackCd = "Navigate back"
    override val profileShareCd = "Share family"
    override val profileShareLabel = "Share"
    override val profileLoading = "Loading family details..."
    override val profileErrorTitle = "Could not load family details"
    override val profileFatherName = "Father's Name"
    override val profileSubCaste = "Sub-caste"
    override val profileVillageCity = "Village / City"
    override val profileArea = "Area"
    override val profileAddress = "Address"
    override val profileMobileNumbers = "Mobile Numbers"
    override val profileCall = "Call"
    override val profileWhatsApp = "WhatsApp"
    override val profileOpenInMaps = "Open in Maps"
    override val profileFamilyCode = "Family Code"
    // Directory Phase 3 — Persons & Person Profile
    override val segmentFamilies = "Families"
    override val segmentPersons = "Persons"
    override val personsLoading = "Loading persons..."
    override val personsEmptyTitle = "No persons found"
    override val personsEmptyMessage = "No persons match your current search or filters."
    override val personProfileTitle = "Person Profile"
    override val personProfileNotAvailable = "Profile not available or not visible"
    override val personDeceasedBadge = "Deceased"
    override val personGender = "Gender"
    override val personDateOfBirth = "Date of Birth"
    override val personDateOfDeath = "Date of Death"
    override val personBiography = "Biography"
    override val personRelativesSection = "Relatives"
    override val personRelativesParents = "Parents"
    override val personRelativesSpouse = "Spouse"
    override val personRelativesChildren = "Children"
    override val personFamiliesSection = "Families"
    override val personPrimaryFamilyBadge = "Primary"
    // Family Tree (Phase 4)
    override val familyTreeButton = "Family Tree"
    override val viewFamilyTreeButton = "View family tree"
    override val treeSearchTitle = "Family Tree"
    override val treeSearchPlaceholder = "Search person by name..."
    override val treeMyTreeButton = "My tree"
    override val treeMyTreeSubtitle = "Jump directly to your linked family tree"
    override val treeSearchPromptTitle = "Explore Family Tree"
    override val treeSearchPromptMessage = "Search for a person to explore their ancestors, siblings, and descendants."
    override val treeSearchEmptyTitle = "No matching people"
    override val treeSearchEmptyMessage = "Try a different name to find someone in the family tree."
    override val treeSearchLoading = "Searching people..."
    override val treeSearchErrorTitle = "Search failed"
    override val treeScreenTitle = "Family Tree"
    override val treeLoading = "Loading family tree..."
    override val treeErrorTitle = "Could not load family tree"
    override val treeEmptyTitle = "No tree data found"
    override val treeEmptyMessage = "No family tree members are available for this person."
    override val treeLimitWarning = "Tree limit reached. Choose a smaller range."
    override val treeRangeCloseFamily = "Close family"
    override val treeRangeExtendedFamily = "Extended family"
    override val treeRangeFullLineage = "Full lineage"
    override val treeViewModeLabel = "View"
    override val treeViewModeFull = "Full"
    override val treeViewModeAncestors = "Ancestors"
    override val treeViewModeDescendants = "Descendants"
    override val treeGenUpFormat = "%d generations up"
    override val treeGenGreatGrandparents = "Great-grandparents"
    override val treeGenGrandparents = "Grandparents"
    override val treeGenParents = "Parents"
    override val treeGenSameGeneration = "Same generation"
    override val treeGenChildren = "Children"
    override val treeGenGrandchildren = "Grandchildren"
    override val treeGenDownFormat = "%d generations down"
    override val treeBadgeRoot = "Root"
    override val treeBadgeSpouse = "Spouse"
    override val treeActionOpenProfile = "Open profile"
    override val treeActionMakeRoot = "Make this the root"
    override val treeNoBiography = "No biography available."
    // Family Tree visual views & exports (Phase 14B)
    override val treeViewTabTree = "Tree"
    override val treeViewTabList = "List"
    override val treeOrientationHorizontal = "Horizontal"
    override val treeOrientationVertical = "Vertical"
    override val treeOrientationToggleCd = "Switch orientation"
    override val treeBadgeMe = "Me"
    override val treeControlZoomInCd = "Zoom in"
    override val treeControlZoomOutCd = "Zoom out"
    override val treeControlFitCd = "Fit to screen"
    override val treeControlCenterRootCd = "Center on root"
    override val treeControlGoToMe = "Go to me"
    override val treeControlFullScreenCd = "Full screen"
    override val treeControlExitFullScreenCd = "Exit full screen"
    override val treeSheetFocusHere = "Focus tree here"
    override val treeSheetViewProfile = "View profile"
    override val treeSheetTapRelativeHint = "Tap a relative to focus on them in the tree"
    override val treeExportMenuCd = "Export options"
    override val treeExportPdf = "Share as PDF"
    override val treeExportCsv = "Share as spreadsheet (CSV)"
    override val treeExportCommunity = "Export whole community"
    override val treeExportWorkingPdf = "Preparing PDF..."
    override val treeExportWorkingCsv = "Preparing CSV..."
    override val treeExportCommunityProgressFormat = "Exporting whole community... %d rows loaded"
    override val treeExportPdfTitleFormat = "Family tree - %s"
    override val treeExportPdfFooter = "Shows only details visible to you and approved relationships."
    override val treeExportFailed = "Export failed."
    override val treeExportEmptyCommunity = "No rows available to export."
    override val treeExportShareChooser = "Share family tree"
    // Events (Phase 5)
    override val eventsTitle = "Events"
    override val eventsSearchPlaceholder = "Search events, venues, or details..."
    override val eventsFilterMyFamily = "My family"
    override val eventsFilterCommunity = "Community"
    override val eventsFilterInvited = "Invited"
    override val eventsFilterCalendar = "Calendar"
    override val eventsCategoryLabel = "Category"
    override val eventsCategoryAll = "All"
    override val eventsCategoryWedding = "Wedding"
    override val eventsCategoryEngagement = "Engagement"
    override val eventsCategoryBirth = "Birth"
    override val eventsCategoryDeathAnnouncement = "Death announcement"
    override val eventsCategoryBesanu = "Fateha / Majlis"
    override val eventsCategoryReligious = "Religious"
    override val eventsCategoryOther = "Other"
    override val eventsStatusCancelled = "Cancelled"
    override val eventsLoading = "Loading events..."
    override val eventsEmptyTitle = "No events"
    override val eventsEmptyMessage = "No events match your current filter or search."
    override val eventsErrorTitle = "Could not load events"
    override val eventsCalendarPrevMonthCd = "Previous month"
    override val eventsCalendarNextMonthCd = "Next month"
    override val eventsCalendarNoEventsOnDay = "No events scheduled for this day."
    override val eventDetailTitle = "Event Details"
    override val eventDetailLoading = "Loading event details..."
    override val eventDetailErrorTitle = "Could not load event"
    override val eventDetailNotFound = "Event not found or unavailable."
    override val eventDetailDateTime = "Date & Time"
    override val eventDetailVenue = "Venue"
    override val eventDetailAddress = "Address"
    override val eventDetailDescription = "Description"
    override val eventActionAddToCalendar = "Add to calendar"
    override val eventActionOpenInMaps = "Open in Maps"
    override val eventActionShare = "Share"
    override val eventRsvpSectionTitle = "RSVP"
    override val eventRsvpLoading = "Loading RSVP..."
    override val eventRsvpGoing = "Going"
    override val eventRsvpMaybe = "Maybe"
    override val eventRsvpDeclined = "Not going"
    override val eventRsvpGuestsLabel = "Additional guests"
    override val eventRsvpGuestsDecreaseCd = "Decrease guests"
    override val eventRsvpGuestsIncreaseCd = "Increase guests"
    override val eventRsvpNoteLabel = "Note (optional)"
    override val eventRsvpNotePlaceholder = "Add an optional note..."
    override val eventRsvpSaveButton = "Save answer"
    override val eventRsvpSavingLabel = "Saving..."
    override val eventRsvpClearButton = "Clear my answer"
    override val eventRsvpSavedFeedback = "Your RSVP has been saved."
    override val eventRsvpClearedFeedback = "Your RSVP has been cleared."
    override val eventRsvpSummaryTitle = "Responses Summary"
    override val eventRsvpGuestsTotalFormat = "+%d guests"
    override val eventRsvpResponsesTitle = "Responses"
    // Business (Phase 6)
    override val businessTitle = "Business Directory"
    override val businessSearchPlaceholder = "Search businesses, services, area, or city..."
    override val businessChipEmergency = "Emergency 24x7"
    override val businessChipVerified = "Verified"
    override val businessChipHomeBased = "Home-based"
    override val businessBadgeVerified = "Verified"
    override val businessBadge24x7 = "24x7"
    override val businessBadgeHomeBased = "Home-based"
    override val businessBadgeDelivery = "Delivery"
    override val businessBadgeOnline = "Online"
    override val businessSortRecommended = "Recommended"
    override val businessSortNewest = "Newest"
    override val businessSortContacted = "Most contacted"
    override val businessFilterCategoryLabel = "Category"
    override val businessFilterListingTypeLabel = "Listing type"
    override val businessFilterServiceModeLabel = "Service mode"
    override val businessFilterCityLabel = "City"
    override val businessFilterCityPlaceholder = "Enter city"
    override val businessFilterPincodeLabel = "Pincode"
    override val businessFilterPincodePlaceholder = "e.g. 363641"
    override val businessCatMedical = "Medical"
    override val businessCatGrocery = "Grocery"
    override val businessCatClothing = "Clothing"
    override val businessCatTuition = "Tuition"
    override val businessCatBeauty = "Beauty"
    override val businessCatHomeRepair = "Home repair"
    override val businessCatFood = "Food"
    override val businessCatRealEstate = "Real estate"
    override val businessCatTransport = "Transport"
    override val businessCatProfessional = "Professional"
    override val businessCatOther = "Other"
    override val businessTypeShop = "Shop"
    override val businessTypeService = "Service"
    override val businessTypeProfession = "Profession"
    override val businessTypeFreelancer = "Freelancer"
    override val businessTypeStartup = "Startup"
    override val businessModeOffline = "Offline"
    override val businessModeOnline = "Online"
    override val businessModeBoth = "Both"
    override val businessLoading = "Loading businesses..."
    override val businessEmptyTitle = "No businesses found"
    override val businessEmptyMessage = "No businesses match your current search or filters."
    override val businessErrorTitle = "Could not load businesses"
    override val businessDetailTitle = "Business Details"
    override val businessDetailLoading = "Loading listing details..."
    override val businessDetailErrorTitle = "Could not load listing"
    override val businessDetailNotAvailable = "Listing not available"
    override val businessDetailPhotosTitle = "Photos"
    override val businessDetailDescription = "Description"
    override val businessDetailCategory = "Category"
    override val businessDetailListingType = "Listing type"
    override val businessDetailWorkingHours = "Working hours"
    override val businessDetailYearEstablished = "Year established"
    override val businessDetailPincode = "Pincode"
    override val businessDetailPhone = "Phone"
    override val businessDetailEmail = "Email"
    override val businessDetailWebsite = "Website"
    override val businessActionRecommend = "Recommend"
    override val businessActionRecommended = "Recommended"
    override val businessMoreOptionsCd = "More options"
    override val businessReportMenuItem = "Report listing"
    override val businessReportDialogTitle = "Report listing"
    override val businessReportReasonLabel = "Reason"
    override val businessReportReasonPlaceholder = "Please describe the issue (at least 10 characters)..."
    override val businessReportMinCharsError = "Please enter at least 10 characters."
    override val businessReportSubmit = "Submit report"
    override val businessReportCancel = "Cancel"
    override val businessReportThankYou = "Thank you for your report. Our team will review this listing."
    // More Tab, Account, Notifications & Trust (Phase 7)
    override val moreTitle = "More"
    override val moreMenuNotifications = "Notifications"
    override val moreMenuNotificationsSubtitle = "Updates from the last 30 days"
    override val moreMenuTrust = "Trust"
    override val moreMenuTrustSubtitle = "Overview, ledger, trustees, and reports"
    override val moreMenuAccount = "Account"
    override val moreMenuAccountSubtitle = "Signed-in details and app version"
    override val moreMenuLanguage = "Language"
    override val moreMenuLanguageSubtitle = "Switch between Gujarati and English"
    override val moreMenuTheme = "Theme"
    override val themeDialogTitle = "Choose theme"
    override val themeSystemDefault = "System default"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val loginToggleThemeToLightCd = "Switch to light theme"
    override val loginToggleThemeToDarkCd = "Switch to dark theme"
    override val moreMenuLogout = "Logout"
    override val moreMenuLogoutSubtitle = "Sign out of your account"
    override val logoutConfirmTitle = "Sign out?"
    override val logoutConfirmMessage = "Are you sure you want to log out of your account?"
    override val logoutConfirmAction = "Logout"
    // Account Screen
    override val accountTitle = "Account"
    override val accountFullName = "Full Name"
    override val accountEmail = "Email"
    override val accountMobile = "Mobile Number"
    override val accountMemberId = "Member ID"
    override val accountRole = "Role"
    override val accountAppVersion = "App Version"
    override val accountDeleteTitle = "Delete my account"
    override val accountDeleteSubtitle = "Contact the community admin to request account deletion"
    override val accountDeleteDialogTitle = "Delete Account"
    override val accountDeleteDialogMessage = "To delete your account or request data removal, please contact the community admin directly. Self-service account deletion is not available in the app."
    override val accountDialogOk = "Got it"
    // Notifications Screen
    override val notificationsTitle = "Notifications"
    override val notificationsMarkAllRead = "Mark all as read"
    override val notificationsLoading = "Loading notifications..."
    override val notificationsErrorTitle = "Could not load notifications"
    override val notificationsEmptyTitle = "No notifications"
    override val notificationsEmptyMessage = "You have no notifications from the last 30 days."
    override val notificationsJustNow = "Just now"
    override val notificationsMinutesAgoFormat = "%d min ago"
    override val notificationsHoursAgoFormat = "%d hours ago"
    override val notificationsDaysAgoFormat = "%d days ago"
    override val notificationsOpenEventHint = "Tap to view event"
    override val notificationsOpenTrustHint = "Tap to open Trust"
    // Trust Screen
    override val trustTitle = "Trust"
    override val trustTabOverview = "Overview"
    override val trustTabLedger = "Ledger"
    override val trustTabTrustees = "Trustees"
    override val trustTabReports = "Reports"
    override val trustLoading = "Loading trust details..."
    override val trustErrorTitle = "Could not load trust data"
    override val trustEmptyTitle = "No trust data available"
    override val trustEmptyMessage = "There are no records available in this section yet."
    override val trustProfileSectionTitle = "Trust Information"
    override val trustRegistrationNo = "Registration No."
    override val trustRegistrationDate = "Registration Date"
    override val trustAddress = "Address"
    override val trustReg12aNo = "12A Registration No."
    override val trustReg80gNo = "80G Registration No."
    override val trustReg80gValidUntil = "80G Valid Until"
    override val trustFundsSectionTitle = "Fund Summary"
    override val trustBalanceLabel = "Current Balance"
    override val trustBalanceAsOfFormat = "As of %s"
    override val trustFyCreditsLabel = "FY Credits"
    override val trustFyDebitsLabel = "FY Debits"
    override val trustAnnualTargetLabel = "Annual Target"
    override val trustLedgerFundLabel = "Fund"
    override val trustLedgerDirectionLabel = "Direction"
    override val trustLedgerDirectionAll = "All"
    override val trustLedgerDirectionCredit = "Credit"
    override val trustLedgerDirectionDebit = "Debit"
    override val trustLedgerFyLabel = "Financial Year"
    override val trustLedgerCategoryLabel = "Category"
    override val trustLedgerMonthLabel = "Month"
    override val trustLedgerReversalBadge = "Reversal"
    override val trustLedgerVoucherFormat = "Voucher #%s"
    override val trustLedgerEmptyTitle = "No ledger entries"
    override val trustLedgerEmptyMessage = "No transactions match the selected filters."
    override val trustTrusteesEmptyTitle = "No trustees listed"
    override val trustTrusteesEmptyMessage = "No active trustees are available right now."
    override val trustTrusteeTermLabel = "Term"
    override val trustTrusteePresent = "Present"
    override val trustReportsEmptyTitle = "No reports published"
    override val trustReportsEmptyMessage = "No published trust reports are available yet."
    override val trustReportsFinancialYearFormat = "FY %s"
    override val trustReportsOpening = "Opening report..."
    override val trustProfileNotSetUp = "Trust profile is not set up yet"
    override val trustFundsEmpty = "No funds yet"
    override val copyErrorButton = "Copy error"
    override val errorCopiedFeedback = "Copied"
    // Phase 8: Trust Donate & Student Aid
    override val trustTabDonate = "Donate"
    override val trustTabStudentAid = "Student Aid"
    override val trustDonateFundTitle = "Education Fund"
    override val trustDonateNotSetUp = "Education Fund is not set up yet"
    override val trustDonateRaisedLabel = "Raised"
    override val trustDonateDisbursedLabel = "Aid Disbursed"
    override val trustDonateStudentsLabel = "Students Supported"
    override val trustDonateDonorsLabel = "Donors"
    override val trustDonateHowToPayTitle = "How to Pay"
    override val trustDonatePayWithUpi = "Pay with UPI app"
    override val trustDonateNoUpiApp = "No UPI app was found on this device. Please use the copy options below."
    override val trustDonateUpiIdLabel = "UPI ID"
    override val trustDonateBankNameLabel = "Bank Name"
    override val trustDonateAccountNameLabel = "Account Name"
    override val trustDonateAccountNoLabel = "Account Number"
    override val trustDonateIfscLabel = "IFSC"
    override val trustDonateQrCaption = "Scan QR code to pay"
    override val trustDonateCopyAction = "Copy"
    override val trustDonateIHavePaidTitle = "I have paid"
    override val trustDonateAmountLabel = "Amount (₹)"
    override val trustDonateDatePaidLabel = "Date Paid"
    override val trustDonateUtrLabel = "UTR / Transaction Reference"
    override val trustDonateUtrHint = "8 to 24 letters or digits"
    override val trustDonatePanLabel = "PAN (Optional)"
    override val trustDonatePanHint = "e.g. ABCDE1234F"
    override val trustDonateShowNameLabel = "Show my name on the donor wall"
    override val trustDonateShowAmountLabel = "Also show my amount"
    override val trustDonateSubmitButton = "Submit Donation"
    override val trustDonateSubmitting = "Submitting..."
    override val trustDonateSuccessMessage = "Thank you. Your donation will be confirmed by the trust officers."
    override val trustDonateErrAmount = "Please enter an amount of at least ₹1."
    override val trustDonateErrDate = "Date paid cannot be in the future."
    override val trustDonateErrUtr = "UTR must be 8 to 24 letters or digits."
    override val trustDonateErrPan = "Enter a valid PAN (for example ABCDE1234F)."
    override val trustDonateMyDonationsTitle = "My Donations"
    override val trustDonateMyDonationsEmpty = "You have not submitted any donations yet."
    override val trustDonateStatusSubmitted = "Pending"
    override val trustDonateStatusConfirmed = "Confirmed"
    override val trustDonateStatusRejected = "Rejected"
    override val trustDonateStatusWithdrawn = "Withdrawn"
    override val trustDonateReceiptFormat = "Receipt #%s"
    override val trustDonateRejectReasonFormat = "Reason: %s"
    override val trustDonateWithdrawButton = "Withdraw"
    override val trustDonateWithdrawConfirmTitle = "Withdraw donation pledge?"
    override val trustDonateWithdrawConfirmMessage = "Are you sure you want to withdraw this submitted donation pledge?"
    override val trustDonateDonorWallTitle = "Donor Wall"
    override val trustDonateDonorWallEmpty = "No donors listed yet."
    override val trustAidGuidelinesTitle = "Student Aid Guidelines"
    override val trustAidNotConfigured = "Student aid settings are not set up yet."
    override val trustAidClosedBanner = "Applications are closed"
    override val trustAidSummaryTitle = "Student Aid Summary"
    override val trustAidAppsReceivedLabel = "Applications Received"
    override val trustAidStudentsHelpedLabel = "Students Helped"
    override val trustAidTotalDisbursedLabel = "Total Disbursed"
    override val trustAidSummaryEmpty = "No summary data available yet."
    override val trustAidMyAppsTitle = "My Applications"
    override val trustAidMyAppsEmpty = "You have not submitted any student aid applications yet."
    override val trustAidRequestedLabel = "Requested"
    override val trustAidApprovedLabel = "Approved"
    override val trustAidDecisionNoteLabel = "Decision Note"
    override val trustAidWithdrawConfirmTitle = "Withdraw application?"
    override val trustAidWithdrawConfirmMessage = "Are you sure you want to withdraw this student aid application?"
    override val trustAidStatusSubmitted = "Submitted"
    override val trustAidStatusUnderReview = "Under Review"
    override val trustAidStatusApproved = "Approved"
    override val trustAidStatusRejected = "Rejected"
    override val trustAidStatusWithdrawn = "Withdrawn"
    override val trustAidStatusDisbursed = "Disbursed"
    override val trustAidApplyButton = "Apply for Student Aid"
    override val trustAidHideFormButton = "Close Form"
    override val trustAidFormTitle = "Student Aid Application"
    override val trustAidRelationLabel = "Applying as"
    override val trustAidRelSelf = "Self"
    override val trustAidRelParent = "Parent"
    override val trustAidRelGuardian = "Guardian"
    override val trustAidRelOther = "Other"
    override val trustAidStudentNameLabel = "Student Full Name"
    override val trustAidCourseLabel = "Course"
    override val trustAidAcademicYearLabel = "Academic Year / Semester"
    override val trustAidInstitutionLabel = "School / College"
    override val trustAidAmountNeededLabel = "Amount Needed (₹)"
    override val trustAidMaxAmountHintFormat = "Maximum amount: %s"
    override val trustAidPurposeLabel = "Purpose"
    override val trustAidPurposeTuition = "Tuition"
    override val trustAidPurposeHostel = "Hostel"
    override val trustAidPurposeBooks = "Books"
    override val trustAidPurposeExamFee = "Exam Fee"
    override val trustAidPurposeTransport = "Transport"
    override val trustAidPurposeOther = "Other"
    override val trustAidNeedStatementLabel = "Need Statement"
    override val trustAidNeedStatementHint = "At least 20 characters"
    override val trustAidFamilyIncomeLabel = "Family Income"
    override val trustAidIncomeBelow1L = "Below ₹1L"
    override val trustAidIncome1L3L = "₹1L – ₹3L"
    override val trustAidIncome3L5L = "₹3L – ₹5L"
    override val trustAidIncomeAbove5L = "Above ₹5L"
    override val trustAidIncomePreferNot = "Prefer not to say"
    override val trustAidContactPhoneLabel = "Contact Phone (Optional)"
    override val trustAidPayeeDetailsLabel = "Payee / Bank Details (Optional)"
    override val trustAidDocumentsTitle = "Documents (up to 5)"
    override val trustAidDocumentsHint = "Image or PDF, max 5 MB each"
    override val trustAidAddDocumentButton = "Add Document"
    override val trustAidChooseFileButton = "Choose File"
    override val trustAidDocTypeMarksheet = "Marksheet"
    override val trustAidDocTypeFeeReceipt = "Fee Receipt"
    override val trustAidDocTypeIncomeProof = "Income Proof"
    override val trustAidDocTypeIdProof = "ID Proof"
    override val trustAidDocTypeOther = "Other"
    override val trustAidDeclarationText = "I declare that the information is true"
    override val trustAidSubmitButton = "Submit Application"
    override val trustAidSubmitting = "Submitting..."
    override val trustAidSuccessMessage = "Your student aid application has been submitted for review."
    override val trustAidPartialDocsWarning = "Your application was still submitted, but these documents failed to upload:"
    override val trustAidErrStudentName = "Enter student full name (max 120 characters)."
    override val trustAidErrCourse = "Enter course (max 160 characters)."
    override val trustAidErrAcademicYear = "Enter academic year or semester (max 40 characters)."
    override val trustAidErrInstitution = "Enter school or college name (max 200 characters)."
    override val trustAidErrAmountMin = "Please enter an amount of at least ₹1."
    override val trustAidErrAmountMaxFormat = "Amount cannot exceed %s."
    override val trustAidErrNeedStatement = "Need statement must be between 20 and 2000 characters."
    override val trustAidErrPhone = "Enter a valid contact phone (8 to 15 digits, +, space, or -)."
    override val trustAidErrFileTooLarge = "File must be 5 MB or smaller."
    override val trustAidErrFileUnreadable = "Unable to read the selected file."
    override val trustAidErrDeclaration = "Please confirm the declaration before submitting."
    override val trustAidConfirmDialogCancel = "Cancel"
    // Phase 9: Admin Part 1
    override val moreMenuAdmin = "Admin"
    override val moreMenuAdminSubtitle = "Dashboard, family management, and corrections"
    override val adminDashboardTitle = "Admin Dashboard"
    override val adminDashboardSummaryTitle = "Overview"
    override val adminDashboardActionsTitle = "Admin Tools"
    override val adminDashboardRefreshCd = "Refresh"
    override val adminDashboardEmptyStats = "No summary metrics available."
    override val adminTileAddFamily = "Add family"
    override val adminTileAddFamilySubtitle = "Create a new family record"
    override val adminTileCorrections = "Corrections"
    override val adminTileCorrectionsSubtitle = "Review member correction suggestions"
    override val adminTileArchiveBin = "Archive and recycle bin"
    override val adminTileArchiveBinSubtitle = "Restore archived or deleted families"
    override val adminAddFamilyTitle = "Add family"
    override val adminEditFamilyTitle = "Edit family"
    override val adminFamilySectionBasic = "Basic details"
    override val adminFamilySectionLocation = "Address & location"
    override val adminFamilySectionMobiles = "Mobile numbers (up to 10)"
    override val adminFamilySectionOccupations = "Occupations (up to 10)"
    override val adminFieldHeadNameGu = "Head name (Gujarati)"
    override val adminFieldHeadNameEn = "Head name (English)"
    override val adminFieldFatherNameGu = "Father name (Gujarati)"
    override val adminFieldFatherNameEn = "Father name (English)"
    override val adminFieldSubCasteGu = "Sub-caste (Gujarati)"
    override val adminFieldSubCasteEn = "Sub-caste (English)"
    override val adminFieldVillageCityGu = "Village / City (Gujarati)"
    override val adminFieldVillageCityEn = "Village / City (English)"
    override val adminFieldAreaGu = "Area (Gujarati)"
    override val adminFieldAreaEn = "Area (English)"
    override val adminFieldAddressGu = "Address (Gujarati)"
    override val adminFieldAddressEn = "Address (English)"
    override val adminFieldHomeMapUrl = "Home map URL (https://...)"
    override val adminFieldMobileNumber = "Mobile number"
    override val adminFieldMobileLabel = "Label (e.g. Home, Office)"
    override val adminAddMobileButton = "Add mobile number"
    override val adminFieldOccupationType = "Occupation type"
    override val adminOccTypeBusiness = "Business"
    override val adminOccTypeJob = "Job"
    override val adminOccTypeProfession = "Profession"
    override val adminOccTypeOther = "Other"
    override val adminFieldOccTitleGu = "Title (Gujarati)"
    override val adminFieldOccTitleEn = "Title (English)"
    override val adminFieldOccOrgGu = "Organization (Gujarati)"
    override val adminFieldOccOrgEn = "Organization (English)"
    override val adminAddOccupationButton = "Add occupation"
    override val adminFamilyCreateButton = "Create family"
    override val adminFamilySaveButton = "Save changes"
    override val adminFamilySaving = "Saving..."
    override val adminFamilyCreatedFormat = "Family created (%s)"
    override val adminFamilySaved = "Saved"
    override val adminErrHeadNameRequired = "Please enter at least one head name (Gujarati or English)."
    override val adminErrHomeMapHttps = "Home map URL must start with https://"
    override val adminDuplicateTitle = "Possible duplicates found"
    override val adminDuplicateSubtitle = "Similar family records already exist. Review before creating:"
    override val adminDuplicateMatchedPrefix = "Matched: "
    override val adminDuplicateMatchedName = "Name"
    override val adminDuplicateMatchedMobile = "Mobile"
    override val adminDuplicateMatchedVillage = "Village"
    override val adminDuplicateMatchedArea = "Area"
    override val adminDuplicateCreateAnyway = "Create anyway"
    override val profileEditAction = "Edit"
    override val profileAdminActionsCd = "Admin actions"
    override val profileActionArchive = "Archive"
    override val profileActionMoveToBin = "Move to recycle bin"
    override val profileArchiveConfirmTitle = "Archive family?"
    override val profileArchiveConfirmMessage = "This family will be hidden from the Directory and can be restored from Archive."
    override val profileBinConfirmTitle = "Move to recycle bin?"
    override val profileBinConfirmMessage = "This family will be moved to the recycle bin. You can restore it later from the recycle bin."
    override val profileSuggestCorrectionButton = "Suggest a correction"
    override val archiveBinTitle = "Archive and recycle bin"
    override val archiveTabArchived = "Archived"
    override val archiveTabRecycleBin = "Recycle bin"
    override val archiveTabDeletedPeople = "Deleted people"
    override val archiveEmptyTitle = "No archived families"
    override val archiveEmptyMessage = "Archived family records will appear here."
    override val binEmptyTitle = "Recycle bin is empty"
    override val binEmptyMessage = "Soft-deleted family records will appear here."
    override val archiveUpdatedAtFormat = "Updated: %s"
    override val binDeletedAtFormat = "Deleted: %s"
    override val adminRestoreButton = "Restore"
    override val adminDeleteForeverButton = "Delete forever"
    override val adminDeleteForeverTitle = "Delete forever?"
    override val adminDeleteForeverMessage = "This cannot be undone. Type DELETE exactly below to permanently delete this family."
    override val adminDeleteForeverPlaceholder = "Type DELETE"
    override val deletedPeopleSearchPlaceholder = "Search deleted people..."
    override val deletedPeopleEmptyMessage = "The recycle bin is empty."
    override val deletedPeopleReasonFormat = "Reason: %s"
    override val deletedPeopleRestoredBanner = "Person restored."
    override val deletedPeoplePermDeletedBanner = "Person permanently deleted."
    override val deletedPersonDeleteForeverMessage = "This cannot be undone. The person and their family links and relationships will be erased for good. Type DELETE to continue."
    override val suggestCorrectionTitle = "Suggest a correction"
    override val suggestCorrectionNoteLabel = "Note (optional)"
    override val suggestCorrectionNoteHint = "Max 500 characters"
    override val suggestCorrectionSubmitButton = "Submit suggestion"
    override val suggestCorrectionNoChangesError = "Please change at least one field"
    override val suggestCorrectionSuccessMessage = "Thank you. Your suggestion will be reviewed."
    override val correctionsInboxTitle = "Corrections"
    override val correctionsFilterAll = "All"
    override val correctionsStatusSubmitted = "Submitted"
    override val correctionsStatusSubAdminRecommended = "Sub-admin recommended"
    override val correctionsStatusSubAdminRejected = "Sub-admin rejected"
    override val correctionsStatusApproved = "Approved"
    override val correctionsStatusRejected = "Rejected"
    override val correctionsEmptyTitle = "No correction requests"
    override val correctionsEmptyMessage = "No correction requests found for this status."
    override val correctionDetailTitle = "Correction details"
    override val correctionMemberNoteTitle = "Member note"
    override val correctionSubAdminNoteTitle = "Sub-admin note"
    override val correctionDecisionNoteTitle = "Decision note"
    override val correctionChangesTableTitle = "Requested changes"
    override val correctionColField = "Field"
    override val correctionColCurrent = "Current"
    override val correctionColRequested = "Requested"
    override val correctionReviewNoteLabel = "Review note (optional)"
    override val correctionDecisionNoteLabel = "Decision note (optional)"
    override val correctionActionRecommend = "Recommend"
    override val correctionActionDoNotRecommend = "Do not recommend"
    override val correctionActionApprove = "Approve"
    override val correctionActionReject = "Reject"
    override val correctionApproveConfirmTitle = "Approve correction?"
    override val correctionApproveConfirmMessage = "Approving will apply these requested changes to the family record."
    // Phase 10: Admin Part 2 — Persons & Relationships
    override val adminTilePersonManagement = "Person management"
    override val adminTilePersonManagementSubtitle = "Add or edit persons, mobiles, privacy, families, and accounts"
    override val adminTileRelationships = "Relationships"
    override val adminTileRelationshipsSubtitle = "Review requests, browse links, and propose changes"
    override val personMgmtTitle = "Person management"
    override val personMgmtSearchPlaceholder = "Search person by name or code..."
    override val personMgmtAddButton = "Add person"
    override val personMgmtAddTitle = "Add person"
    override val personMgmtDetailTitle = "Person details"
    override val personMgmtEmptyTitle = "No persons found"
    override val personMgmtEmptyMessage = "Try searching with a different name or person code."
    override val personMgmtTabDetails = "Details"
    override val personMgmtTabMobiles = "Mobiles"
    override val personMgmtTabPrivacy = "Privacy"
    override val personMgmtTabFamilies = "Families"
    override val personMgmtTabAccount = "Account"
    override val personFieldFirstNameGu = "First name (Gujarati)"
    override val personFieldFirstNameEn = "First name (English)"
    override val personFieldMiddleNameGu = "Middle name (Gujarati)"
    override val personFieldMiddleNameEn = "Middle name (English)"
    override val personFieldLastNameGu = "Last name (Gujarati)"
    override val personFieldLastNameEn = "Last name (English)"
    override val personFieldGender = "Gender *"
    override val personGenderMale = "Male"
    override val personGenderFemale = "Female"
    override val personGenderOther = "Other"
    override val personGenderUnknown = "Unknown"
    override val personGenderNote = "Do not infer gender from a name. If it is not known, select Unknown."
    override val personFieldDob = "Date of birth (optional)"
    override val personFieldDod = "Date of death (optional)"
    override val personFieldIsDeceased = "Deceased"
    override val personFieldBioGu = "Biography (Gujarati)"
    override val personFieldBioEn = "Biography (English)"
    override val personFieldStatus = "Status"
    override val personStatusActive = "Active"
    override val personStatusArchived = "Archived"
    override val personStatusDeceased = "Deceased"
    override val personAssignedFamilyLabel = "Assigned family *"
    override val personSelectFamilyButton = "Select family"
    override val personPickerFamilyTitle = "Select family"
    override val personPickerFamilySearchHint = "Search by head name or family code..."
    override val personPickerFamilyEmpty = "No families found."
    override val personCreateButton = "Create person"
    override val personSaveButton = "Save changes"
    override val personCreatedBanner = "Person created successfully."
    override val personUpdatedBanner = "Person details saved."
    override val personErrNameRequired = "Please enter at least a first name (Gujarati or English)."
    override val personErrGenderRequired = "Please select a gender."
    override val personErrFamilyRequired = "Please select an assigned family."
    override val personDateSelectPlaceholder = "Select date"
    override val personDateClearCd = "Clear date"
    override val personDateOk = "Select"
    override val personMobilesEmptyTitle = "No mobile numbers"
    override val personMobilesEmptyMessage = "No mobile numbers have been added for this person yet."
    override val personMobilesAddButton = "Add mobile"
    override val personMobilesEditTitle = "Edit mobile"
    override val personMobilesAddTitle = "Add mobile"
    override val personMobilesVisibilityLabel = "Visibility"
    override val personVisibilityPublic = "Public"
    override val personVisibilityMembers = "Members"
    override val personVisibilityPrivate = "Private"
    override val personMobilesInvalidError = "Please enter a valid 10-digit Indian mobile number."
    override val personMobilesDeleteTitle = "Delete mobile number?"
    override val personMobilesDeleteMessage = "Are you sure you want to remove this mobile number?"
    override val personMobilesDeleteButton = "Delete"
    override val personPrivacyHeader = "Per-field visibility"
    override val personPrivacyFieldName = "Name"
    override val personPrivacyFieldGender = "Gender"
    override val personPrivacyFieldDob = "Date of birth"
    override val personPrivacyFieldDod = "Date of death"
    override val personPrivacyFieldPhoto = "Photo"
    override val personPrivacyFieldBio = "Biography"
    override val personPrivacyFieldMobile = "Mobile"
    override val personFamiliesEmptyTitle = "No family links"
    override val personFamiliesEmptyMessage = "This person is not linked to any family yet."
    override val personFamiliesAddButton = "Add family link"
    override val personFamiliesSetPrimary = "Set primary"
    override val personFamiliesPrimaryBadge = "Primary"
    override val personFamiliesDeleteTitle = "Delete family link?"
    override val personFamiliesDeleteMessage = "This removes the link between this person and the family record."
    override val personAccountEmptyTitle = "No account linked"
    override val personAccountEmptyMessage = "Use Link an account below to associate a login with this person."
    override val personAccountLinkButton = "Link an account"
    override val personAccountPickerTitle = "Select an active account"
    override val personAccountPickerSearchHint = "Search by name, login, or member code..."
    override val personAccountPickerEmpty = "No active profiles found."
    override val personAccountVerifyButton = "Verify"
    override val personAccountVerifyTitle = "Verify account link?"
    override val personAccountVerifyMessage = "A verified link gives that login access to this person's own tree and privacy."
    override val personAccountDeleteTitle = "Delete account link?"
    override val personAccountDeleteMessage = "Deleting this link removes that login's access to this person's own tree and privacy."
    override val personAccountRejectTitle = "Reject account link?"
    override val personAccountNoteLabel = "Note (optional)"
    override val deletePersonButton = "Delete person"
    override val deletePersonDialogTitle = "Delete person?"
    override val deletePersonImpactLoading = "Checking linked records..."
    override val deletePersonImpactSummaryTitle = "Impact summary"
    override val deletePersonImpactApprovedFamilyLinks = "Approved family links"
    override val deletePersonImpactPendingFamilyLinks = "Pending family links"
    override val deletePersonImpactApprovedRelationships = "Approved relationships"
    override val deletePersonImpactMobileNumbers = "Mobile numbers"
    override val deletePersonImpactVerifiedAccounts = "Verified accounts"
    override val deletePersonImpactOwnedActiveBusinesses = "Owned active businesses"
    override val deletePersonLinkedAccountNote = "A login account is linked to this person. The account stays active; disable it separately under Accounts if needed."
    override val deletePersonReasonLabel = "Reason for deletion *"
    override val deletePersonReasonPlaceholder = "Minimum 3 characters (max 300)"
    override val deletePersonExplanation = "The person moves to the recycle bin and disappears from the directory, search and family tree. You can restore them later."
    override val deletePersonConfirmButton = "Move to recycle bin"
    override val personMovedToRecycleBinBannerFormat = "%s moved to the recycle bin (Dashboard > Archive / Recycle Bin > Deleted people)."
    override val relationshipsTitle = "Relationships"
    override val relationshipsTabRequests = "Requests"
    override val relationshipsTabList = "Relationships"
    override val relationshipsTabAddPropose = "Add / Propose"
    override val relTypeParentChild = "Parent and child"
    override val relTypeSpouse = "Spouse"
    override val relTypeParentChildHint = "Person A is the parent, Person B is the child"
    override val relScopePending = "Pending"
    override val relScopeHistory = "History"
    override val relActionAdd = "Add"
    override val relActionChange = "Change"
    override val relActionEnd = "End"
    override val relActionRemove = "Remove"
    override val relActionAddLong = "Add relationship"
    override val relActionChangeLong = "Change relationship"
    override val relActionEndLong = "End relationship"
    override val relActionRemoveLong = "Remove relationship (history is kept)"
    override val relRequestsEmptyTitle = "No relationship requests"
    override val relRequestsEmptyMessage = "There are no relationship requests in this view."
    override val relRequesterFormat = "Requested by: %s"
    override val relRequesterNoteTitle = "Requester note"
    override val relValidPeriodLabel = "Valid period"
    override val relDecideApproveTitle = "Approve relationship?"
    override val relDecideApproveMessage = "This will finalize and apply the relationship request."
    override val relDecideRejectTitle = "Reject relationship?"
    override val relDecideRejectMessage = "This will reject the relationship request."
    override val relReviewRecommendTitle = "Recommend relationship?"
    override val relReviewDoNotRecommendTitle = "Do not recommend?"
    override val relListSearchPlaceholder = "Search relationships by name or code..."
    override val relListStatusAll = "All"
    override val relListStatusApproved = "Approved"
    override val relListStatusPending = "Pending"
    override val relListShowingFormat = "Showing %d of %d"
    override val relListEmptyTitle = "No relationships found"
    override val relListEmptyMessage = "No relationships match your current search or status filter."
    override val relListActionChange = "Change"
    override val relListActionEnd = "End"
    override val relListActionRemove = "Remove"
    override val relAddActionLabel = "Action"
    override val relAddExistingLabel = "Existing relationship *"
    override val relAddSelectExistingButton = "Select existing relationship"
    override val relAddExistingPickerTitle = "Select existing relationship"
    override val relAddPersonALabel = "Person A *"
    override val relAddPersonAParentLabel = "Person A (Parent) *"
    override val relAddPersonBLabel = "Person B *"
    override val relAddPersonBChildLabel = "Person B (Child) *"
    override val relAddSelectPersonButton = "Select person"
    override val relPersonPickerTitle = "Select person"
    override val relPersonPickerSearchHint = "Search person by name or code..."
    override val relPersonPickerEmpty = "No persons found."
    override val relAddTypeLabel = "Relationship type"
    override val relAddValidFromLabel = "Valid from (optional)"
    override val relAddValidToLabel = "Valid to (optional)"
    override val relAddNoteLabel = "Proposal note (optional)"
    override val relAddSubmitCreate = "Create relationship"
    override val relAddSubmitProposal = "Send proposal"
    override val relAddConfirmCreateTitle = "Create relationship immediately?"
    override val relAddConfirmCreateMessage = "This creates the relationship immediately as final approved, with no proposal."
    override val relAddCreatedBanner = "Relationship created successfully."
    override val relAddProposalSentBanner = "Proposal sent. It will not appear in the tree until finally approved."
    override val relErrPersonsRequired = "Please select both Person A and Person B."
    override val relErrSamePerson = "Person A and Person B must be different people."
    override val relErrExistingRequired = "Please select an existing relationship for this action."
    override val relDuplicateExistingTitle = "Existing relationship for this pair"
    // Phase 11: Events Management & Business Management
    override val eventsCreateButton = "Create event"
    override val eventFormCreateTitle = "Create event"
    override val eventFormEditTitle = "Edit event"
    override val eventFieldTitleGu = "Title (Gujarati) *"
    override val eventFieldTitleEn = "Title (English)"
    override val eventFieldDescGu = "Description (Gujarati)"
    override val eventFieldDescEn = "Description (English)"
    override val eventFieldStartAt = "Start date & time *"
    override val eventFieldEndAt = "End date & time (optional)"
    override val eventFieldPickDate = "Date"
    override val eventFieldPickTime = "Time"
    override val eventFieldVenueGu = "Venue (Gujarati)"
    override val eventFieldVenueEn = "Venue (English)"
    override val eventFieldAddressGu = "Address (Gujarati)"
    override val eventFieldAddressEn = "Address (English)"
    override val eventFieldImageUrl = "Image URL (optional)"
    override val eventFieldEnableRsvp = "Enable RSVP"
    override val eventAudienceTitle = "Audience"
    override val eventAudienceFamily = "My family"
    override val eventAudienceSelected = "Selected families"
    override val eventAudienceCommunity = "Whole community"
    override val eventAudienceReadOnlyHint = "Audience scope and family cannot be changed after creation."
    override val eventAudienceAddFamily = "Select families"
    override val eventAudienceAddPerson = "Add person"
    override val eventAudiencePreviewFormat = "About %d people will see this"
    override val eventAudiencePreviewLoading = "Estimating audience..."
    override val eventSaveDraftButton = "Save as draft"
    override val eventPublishButton = "Publish"
    override val eventSaveChangesButton = "Save changes"
    override val eventStatusDraft = "Draft"
    override val eventErrTitleGuRequired = "Please enter the Gujarati title."
    override val eventErrStartRequired = "Please choose a start date and time."
    override val eventErrEndBeforeStart = "End date and time must be after start date and time."
    override val eventErrFamilyRequired = "Please select a family."
    override val eventErrTargetsRequired = "Select at least one family."
    override val eventErrNoChanges = "No changes to save."
    override val eventSimilarTitle = "Similar events found"
    override val eventSimilarSubtitle = "Events like this already exist. Review them before continuing:"
    override val eventSimilarContinue = "Continue anyway"
    override val eventSimilarGoBack = "Go back"
    override val eventManageCd = "Manage event"
    override val eventManageEdit = "Edit"
    override val eventManagePublish = "Publish"
    override val eventManageCancel = "Cancel event"
    override val eventManageHistory = "Change history"
    override val eventManageCoOrganizers = "Co-organizers"
    override val eventPublishConfirmTitle = "Publish event?"
    override val eventPublishConfirmMessage = "Publishing makes this event visible to the selected audience."
    override val eventCancelDialogTitle = "Cancel event?"
    override val eventCancelReasonLabel = "Reason (optional)"
    override val eventCancelConfirmButton = "Cancel event"
    override val eventHistoryTitle = "Change history"
    override val eventHistoryEmptyTitle = "No change history"
    override val eventHistoryEmptyMessage = "No revisions have been recorded for this event yet."
    override val eventCoOrganizersTitle = "Co-organizers"
    override val eventCoOrganizersAddButton = "Add co-organizer"
    override val eventCoOrganizersSearchHint = "Search by name or member code..."
    override val eventCoOrganizersEmptyTitle = "No co-organizers"
    override val eventCoOrganizersEmptyMessage = "Add co-organizers to help manage this event."
    override val eventCoOrganizersRemoveTitle = "Remove co-organizer?"
    override val eventCoOrganizersRemoveMessage = "This person will no longer be able to manage this event."
    override val eventCoOrganizersRemoveButton = "Remove"
    override val businessAddListingButton = "+ Add listing"
    override val businessFormCreateTitle = "Add listing"
    override val businessFormEditTitle = "Edit listing"
    override val businessFieldNameGu = "Business name (Gujarati) *"
    override val businessFieldNameEn = "Business name (English) *"
    override val businessFieldSubCategory = "Sub-category (optional)"
    override val businessFieldDescGu = "Description (Gujarati)"
    override val businessFieldDescEn = "Description (English)"
    override val businessFieldAddressGu = "Address (Gujarati)"
    override val businessFieldAddressEn = "Address (English)"
    override val businessFieldAreaGu = "Area (Gujarati)"
    override val businessFieldAreaEn = "Area (English)"
    override val businessFieldCityGu = "City (Gujarati)"
    override val businessFieldCityEn = "City (English)"
    override val businessFieldPincode = "Pincode (6 digits)"
    override val businessFieldMapUrl = "Map URL (https://...)"
    override val businessFieldPhone = "Phone (10-digit Indian number)"
    override val businessFieldWhatsapp = "WhatsApp (10-digit Indian number)"
    override val businessFieldEmail = "Email"
    override val businessFieldWebsite = "Website (http:// or https://)"
    override val businessFieldHomeBased = "Home-based business"
    override val businessHomeBasedNotice = "Public profile will show area/city and WhatsApp/Call only. The street address is stored for the owner and admins"
    override val businessFieldWorkingHours = "Working hours"
    override val businessFieldYearEstablished = "Year established"
    override val businessFieldOffersDelivery = "Offers delivery"
    override val businessFieldOffersOnline = "Offers online service"
    override val businessFieldEmergency24x7 = "Emergency 24x7"
    override val businessFieldLogoUrl = "Logo URL (optional)"
    override val businessFieldPhotoUrls = "Photo URLs (optional)"
    override val businessAddPhotoUrlButton = "Add photo URL"
    override val businessFormSubmitButton = "Submit listing"
    override val businessFormSaveButton = "Save changes"
    override val businessCreatedPendingBanner = "Submitted. Your listing will appear after admin approval."
    override val businessUpdatedBanner = "Listing updated."
    override val businessErrNameGuRequired = "Please enter the Gujarati business name."
    override val businessErrNameEnRequired = "Please enter the English business name for search."
    override val businessErrContactRequired = "Please enter at least a phone number or a WhatsApp number."
    override val businessErrInvalidPhone = "Please enter a valid 10-digit Indian phone number."
    override val businessErrInvalidWhatsapp = "Please enter a valid 10-digit Indian WhatsApp number."
    override val businessErrInvalidPincode = "Pincode must be exactly 6 digits."
    override val businessErrInvalidMapUrl = "Map URL must start with https://"
    override val businessErrInvalidWebsite = "Website must start with http:// or https://"
    override val businessErrInvalidYearFormat = "Year established must be between 1800 and %d."
    override val businessErrNoChanges = "No changes to save."
    override val businessOwnerPanelTitle = "Owner panel"
    override val businessOwnerEditButton = "Edit listing"
    override val businessStatViews = "Views"
    override val businessStatWhatsapp = "WhatsApp"
    override val businessStatCalls = "Calls"
    override val businessStatSaves = "Saves"
    override val businessStatRecommends = "Recommends"
    override val adminTileBusinessListings = "Business listings"
    override val adminTileBusinessListingsSubtitle = "Verify, approve, archive, or reject listings"
    override val adminBusinessModTitle = "Business listings"
    override val adminBusinessSearchHint = "Search by name, category, or city..."
    override val adminBusinessStatusLive = "Live"
    override val adminBusinessStatusPending = "Pending"
    override val adminBusinessStatusArchived = "Archived"
    override val adminBusinessStatusRejected = "Rejected"
    override val adminBusinessStatusDraft = "Draft"
    override val adminBusinessActionVerify = "Verify"
    override val adminBusinessActionApprove = "Approve"
    override val adminBusinessActionArchive = "Archive"
    override val adminBusinessActionReject = "Reject"
    override val adminBusinessActionMovePending = "Move to pending"
    override val adminBusinessRejectDialogTitle = "Reject listing?"
    override val adminBusinessRejectReasonLabel = "Reason (at least 5 characters)"
    override val adminBusinessRejectMinChars = "Please enter at least 5 characters."
    override val adminBusinessRejectionReasonPrefix = "Reason: "
    override val adminBusinessEmptyTitle = "No business listings"
    override val adminBusinessEmptyMessage = "No business listings match the current filter."
    // Trust officer tools (Phase 12)
    override val trustTabOfficerTools = "Officer tools"
    override val officerChipEntries = "Entries"
    override val officerChipApprovals = "Approvals"
    override val officerChipDonations = "Donations"
    override val officerChipStudentAid = "Student aid"
    override val officerChipBalances = "Balances"
    override val officerNoAccessMessage = "You do not have Trust officer permissions."
    override val officerEntriesInProgress = "In progress"
    override val officerEntriesApproved = "Approved"
    override val officerEntriesAddButton = "Add entry"
    override val officerEntriesEmptyInProgress = "No entries in progress."
    override val officerEntriesEmptyApproved = "No approved entries yet."
    override val officerFormAddTitle = "Add entry"
    override val officerFormEditTitle = "Edit entry"
    override val officerFormFundLabel = "Fund *"
    override val officerFormDateLabel = "Date (YYYY-MM-DD) *"
    override val officerFormDirectionLabel = "Direction *"
    override val officerFormAmountLabel = "Amount (₹) *"
    override val officerFormCategoryLabel = "Category *"
    override val officerFormDescGuLabel = "Description (Gujarati)"
    override val officerFormDescEnLabel = "Description (English)"
    override val officerFormVoucherLabel = "Voucher number"
    override val officerFormInternalRefLabel = "Internal reference (Officers only)"
    override val officerFormInternalRefHelper = "Officers only"
    override val officerFormAttachmentLabel = "Attachment (optional)"
    override val officerFormAttachmentHint = "Image or PDF, max 10 MB"
    override val officerFormChooseFile = "Choose file"
    override val officerFormChangeFile = "Change file"
    override val officerFormRemoveFile = "Remove file"
    override val officerFormSaveButton = "Save"
    override val officerFormSaving = "Saving..."
    override val officerFormErrFundRequired = "Please select a fund."
    override val officerFormErrCategoryRequired = "Please select a category."
    override val officerFormErrAmountInvalid = "Amount must be greater than 0 with up to 2 decimals."
    override val officerFormErrDateFuture = "Date cannot be in the future."
    override val officerFormErrDateRequired = "Please select a valid date."
    override val officerFormErrFileTooLarge = "File must be 10 MB or smaller."
    override val officerFormErrFileUnreadable = "Could not read the selected file."
    override val officerFormErrStatementFileRequired = "Bank statement file is required."
    override val officerFormErrBalanceInvalid = "Please enter a valid closing balance."
    override val officerActionEdit = "Edit"
    override val officerActionSubmitForApproval = "Submit for approval"
    override val officerActionSubmit = "Submit"
    override val officerActionWithdraw = "Withdraw"
    override val officerActionDelete = "Delete"
    override val officerActionCreateReversal = "Create reversal"
    override val officerActionViewAttachment = "Attachment"
    override val officerActionApprove = "Approve"
    override val officerActionReject = "Reject"
    override val officerActionConfirm = "Confirm"
    override val officerActionStartReview = "Start review"
    override val officerActionRecordPayment = "Record payment"
    override val officerStatusDraft = "Draft"
    override val officerStatusPendingApproval = "Pending approval"
    override val officerStatusApproved = "Approved"
    override val officerStatusRejected = "Rejected"
    override val officerStatusSubmitted = "Submitted"
    override val officerStatusUnderReview = "Under review"
    override val officerStatusWithdrawn = "Withdrawn"
    override val officerStatusDisbursed = "Disbursed"
    override val officerDeleteConfirmTitle = "Delete item?"
    override val officerDeleteConfirmMessage = "Are you sure you want to delete this record?"
    override val officerApproveConfirmTitle = "Approve item?"
    override val officerApproveConfirmMessage = "Confirm approval of this record?"
    override val officerRejectDialogTitle = "Reject item"
    override val officerRejectReasonLabel = "Reason (required)"
    override val officerRejectReasonRequired = "Please enter a reason to reject."
    override val officerReversalDialogTitle = "Create reversal"
    override val officerReversalReasonLabel = "Reason (at least 5 characters)"
    override val officerReversalReasonMinChars = "Please enter a reason of at least 5 characters."
    override val officerReversalSentBanner = "Reversal sent for approval."
    override val officerWaitingAnotherApprover = "Waiting for another approver"
    override val officerApprovalsPendingTxns = "Pending transactions"
    override val officerApprovalsPendingStatements = "Pending statements"
    override val officerApprovalsEmpty = "Nothing waiting for approval."
    override val officerApprovalsStatementBalanceLabel = "Closing balance"
    override val officerApprovalsAsOfLabel = "As of"
    override val officerPledgesEmpty = "No pending donation pledges."
    override val officerPledgePaidOnLabel = "Paid on"
    override val officerPledgeUtrLabel = "UTR"
    override val officerPledgePanLabel = "PAN"
    override val officerPledgeShowNameLabel = "Show name"
    override val officerPledgeShowAmountLabel = "Show amount"
    override val officerPledgeYes = "Yes"
    override val officerPledgeNo = "No"
    override val officerPledgeConfirmTitle = "Confirm donation?"
    override val officerPledgeConfirmMessage = "Confirm that this donation has been received?"
    override val officerPledgeConfirmedBannerFormat = "Confirmed. Receipt no. %s. The ledger entry now waits for a second officer's approval."
    override val officerPledgeRejectTitle = "Reject donation?"
    override val officerPledgeRejectReasonLabel = "Reason (shown to donor)"
    override val officerAidFilterOpen = "Open"
    override val officerAidFilterRejectedWithdrawn = "Rejected / Withdrawn"
    override val officerAidFilterDisbursed = "Disbursed"
    override val officerAidFilterAll = "All"
    override val officerAidEmpty = "No applications found for this filter."
    override val officerAidApplicantLabel = "Applicant"
    override val officerAidPhoneLabel = "Contact phone"
    override val officerAidPayeeLabel = "Payee details"
    override val officerAidIncomeLabel = "Income band"
    override val officerAidPurposeLabel = "Purpose"
    override val officerAidNeedLabel = "Need statement"
    override val officerAidRequestedLabel = "Requested"
    override val officerAidApprovedLabel = "Approved"
    override val officerAidDecisionNoteLabel = "Decision note"
    override val officerAidDocumentsToggle = "Documents"
    override val officerAidDocumentsEmpty = "No documents attached."
    override val officerAidSelfNote = "You cannot review or act on your own application."
    override val officerAidApprovedAmountLabel = "Approved amount (₹)"
    override val officerAidApprovedAmountRangeFormat = "Amount must be between ₹1 and %s."
    override val officerAidNoteLabel = "Note (shown to applicant; required to reject)"
    override val officerAidNoteRequiredToReject = "A note is required to reject."
    override val officerAidDisburseTitle = "Record payment?"
    override val officerAidDisburseMessage = "Record payment of the approved amount? The ledger entry will go to another officer for approval."
    override val officerAidDisbursedBannerFormat = "Payment recorded (entry %s). Sent to another officer for approval."
    override val officerBalancesAddTitle = "Add bank statement"
    override val officerBalancesAsOfDateLabel = "As-of date (YYYY-MM-DD) *"
    override val officerBalancesClosingBalanceLabel = "Closing balance (₹) *"
    override val officerBalancesStatementFileLabel = "Bank statement file (required) *"
    override val officerBalancesSaveSubmitButton = "Save & submit for approval"
    override val officerBalancesMyStatements = "My bank statements"
    override val officerBalancesEmpty = "No bank statements recorded yet."
    override val officerBalancesSubmittedBanner = "Bank statement saved and submitted for approval."
    override val officerRejectionReasonPrefix = "Rejection reason: "
    // Phase 13: Super Admin setup & Family Visibility
    override val adminSuperSectionTitle = "Super Admin setup"
    override val adminTileAccounts = "Accounts"
    override val adminTileAccountsSubtitle = "Create, activate, deactivate, and reset passwords"
    override val adminTileAssignments = "Sub-admin assignments"
    override val adminTileAssignmentsSubtitle = "Assign families, villages, areas, and permissions"
    override val adminTilePrivacyRules = "Privacy rules"
    override val adminTilePrivacyRulesSubtitle = "Manage bulk field visibility rules"
    override val adminTileSubCastes = "Sub-caste names"
    override val adminTileSubCastesSubtitle = "Rename or merge sub-caste spellings"
    override val adminTileSearchWords = "Search words"
    override val adminTileSearchWordsSubtitle = "Manage search synonym pairs"
    override val adminTileSettings = "Settings"
    override val adminTileSettingsSubtitle = "Global field visibility and member proposals"
    override val saFilterAll = "All"
    override val saStatusActive = "Active"
    override val saStatusInactive = "Inactive"
    override val saAccountsEmpty = "No accounts found."
    override val saLoadMore = "Load more"
    override val saCreateAccountButton = "Create account"
    override val saCreateAccountTitle = "Create account"
    override val saAccountCreatedBanner = "Account created"
    override val saDeactivateConfirmTitle = "Deactivate account?"
    override val saDeactivateConfirmMessage = "This account will no longer be able to sign in until reactivated."
    override val saDeactivateAction = "Deactivate"
    override val saDisplayNameLabel = "Display name *"
    override val saRoleLabel = "Role *"
    override val saLoginIdLabel = "Login ID (mobile or Member ID) *"
    override val saLoginIdMemberHint = "Entered by the member at sign-in"
    override val saLoginIdOptionalLabel = "Login ID (optional)"
    override val saEmailRequiredLabel = "Email *"
    override val saMemberCodeOptionalLabel = "Member code (optional)"
    override val saPasswordLabel = "Password (10 to 128 characters) *"
    override val saConfirmPasswordLabel = "Confirm password *"
    override val saShowPasswordCd = "Show password"
    override val saHidePasswordCd = "Hide password"
    override val saResetPasswordButton = "Reset password"
    override val saResetPasswordTitle = "Reset password"
    override val saResetPasswordSuccess = "Password updated"
    override val saErrDisplayName = "Display name must be 2 to 120 characters."
    override val saErrPasswordLength = "Password must be 10 to 128 characters."
    override val saErrPasswordMismatch = "Passwords do not match."
    override val saErrMemberCode = "Member code must be 5 to 32 characters (letters, digits, +, _, -)."
    override val saErrLoginIdRequired = "Login ID is required for member accounts."
    override val saErrEmailRequired = "A valid email address is required for sub-admin accounts."
    override val saAssignmentsEmpty = "No sub-admin assignments yet."
    override val saAssignmentCreateButton = "Add assignment"
    override val saAssignmentCreateTitle = "Create sub-admin assignment"
    override val saAssignmentPickSubAdmin = "Select sub-admin *"
    override val saAssignmentPickSubAdminTitle = "Select sub-admin"
    override val saAssignmentScopeTitle = "Scope (at least one required)"
    override val saAssignmentScopeHint = "Choose a family, village key, or area key"
    override val saAssignmentPickFamily = "Search and pick a family"
    override val saAssignmentClearFamily = "Remove family"
    override val saAssignmentVillageKeyLabel = "Village key"
    override val saAssignmentAreaKeyLabel = "Area key"
    override val saAssignmentPermissionsTitle = "Permissions"
    override val saAssignmentDeleteTitle = "Delete assignment?"
    override val saAssignmentDeleteMessage = "Are you sure you want to remove this sub-admin assignment?"
    override val saAssignmentCreatedBanner = "Assignment created"
    override val saAssignmentErrSubAdminRequired = "Please choose a sub-admin."
    override val saAssignmentErrScopeRequired = "Select at least one family, village key, or area key."
    override val saPermView = "View"
    override val saPermEdit = "Edit"
    override val saPermUploadPhoto = "Upload photo"
    override val saPermManageMobile = "Manage mobile"
    override val saPermReviewCorrections = "Review corrections"
    override val saPermRestore = "Restore"
    override val saPrivacyEmpty = "No privacy rules yet."
    override val saPrivacyCreateButton = "Add rule"
    override val saPrivacyCreateTitle = "Create privacy rule"
    override val saPrivacyEditTitle = "Edit privacy rule"
    override val saPrivacyEnabled = "Enabled"
    override val saPrivacyDisabled = "Disabled"
    override val saPrivacyMatchedPeopleFormat = "matched %d people"
    override val saPrivacyRuleNameLabel = "Rule name *"
    override val saPrivacyGenderLabel = "Gender filter"
    override val saPrivacyVillageLabel = "Village filter"
    override val saPrivacyAnyOption = "Any"
    override val saPrivacyFieldsLabel = "Fields (select at least one) *"
    override val saPrivacyVisibilityLabel = "Visibility *"
    override val saPrivacyPreviewFormat = "This rule matches %d people in %d families"
    override val saPrivacyPreviewLoading = "Calculating preview..."
    override val saPrivacySaveButton = "Save"
    override val saPrivacySaveApplyButton = "Save and apply now"
    override val saPrivacyApplyNowButton = "Apply now"
    override val saPrivacyApplyConfirmTitle = "Apply privacy rule now?"
    override val saPrivacyApplyConfirmFormat = "This changes the privacy of %d people immediately."
    override val saPrivacyAppliedBannerFormat = "Updated privacy for %d people."
    override val saPrivacySavedBanner = "Privacy rule saved"
    override val saPrivacyDeleteTitle = "Delete privacy rule?"
    override val saPrivacyDeleteMessage = "Are you sure you want to delete this privacy rule?"
    override val saPrivacyErrNameRequired = "Rule name is required."
    override val saPrivacyErrFieldsRequired = "Select at least one field."
    override val saVisibilityPublic = "Public"
    override val saVisibilityMembers = "Members"
    override val saVisibilityPrivate = "Private"
    override val saFieldMobile = "Mobile"
    override val saFieldPhoto = "Photo"
    override val saFieldName = "Name"
    override val saFieldGender = "Gender"
    override val saFieldDob = "Date of birth"
    override val saFieldDod = "Date of death"
    override val saFieldBiography = "Biography"
    override val saSubCastesSearchHint = "Search sub-caste names..."
    override val saSubCastesEmpty = "No sub-caste names found."
    override val saSubCastesFamilyCountFormat = "%d families"
    override val saSubCastesRenameAction = "Rename / merge"
    override val saSubCastesRenameTitle = "Rename / merge sub-caste"
    override val saSubCastesNewGuLabel = "New Gujarati spelling *"
    override val saSubCastesNewEnLabel = "New English spelling *"
    override val saSubCastesBothRequired = "Both Gujarati and English spellings are required."
    override val saSubCastesConfirmTitle = "Confirm rename / merge"
    override val saSubCastesConfirmFormat = "%d families will be updated. Records with the same new name will be merged."
    override val saSubCastesUpdatedBannerFormat = "Updated %d families."
    override val saSynonymsEmpty = "No search words yet."
    override val saSynonymsTermALabel = "Term A *"
    override val saSynonymsTermBLabel = "Term B *"
    override val saSynonymsAddButton = "Add"
    override val saSynonymsErrRequired = "Both terms are required."
    override val saSynonymsErrSame = "Terms must be different from each other."
    override val saSynonymsDeleteTitle = "Delete search word pair?"
    override val saSynonymsDeleteMessage = "Remove this search synonym pair?"
    override val saSettingsFieldSectionTitle = "Global field visibility"
    override val saSettingsPublicHint = "On = Public • Off = Members"
    override val saSettingsAllowProposals = "Allow members to propose relationships"
    override val saSettingsSaveButton = "Save settings"
    override val saSettingsSavedBanner = "Saved"
    override val saFieldHeadName = "Family head name"
    override val saFieldFatherName = "Father name"
    override val saFieldSubCaste = "Sub-caste"
    override val saFieldVillageCity = "Village / City"
    override val saFieldArea = "Area"
    override val saFieldAddress = "Address"
    override val saFieldHomeMapUrl = "Map link"
    override val saFieldMobileNumbers = "Mobile numbers"
    override val saFieldOccupation = "Occupation"
    override val saFieldOccupations = "Occupations"
    override val saFieldPersonProfile = "Person profile"
    override val profileMenuVisibility = "Visibility"
    override val familyVisibilityTitle = "Family visibility"
    override val familyVisibilityRecordTitle = "Record visibility"
    override val familyVisibilityFieldsTitle = "Field visibility"
    override val familyVisibilityPublicConfirmTitle = "Make record Public?"
    override val familyVisibilityPublicConfirmMessage = "This will make the family record publicly visible. Confirm?"
    override val familyVisibilityUpdatedBanner = "Visibility updated"
    // Coming soon tabs
    override val comingSoonBadge = "Coming Soon"
    override val eventsComingSoonMessage = "Upcoming community gatherings and events will appear here soon."
    override val businessComingSoonMessage = "Community business listings and services will appear here soon."
    override val moreComingSoonMessage = "Additional community tools and preferences will appear here soon."
    // Phase 15 Part A: Guest browsing & Admin bulk import info
    override val guestLoginButton = "Login"
    override val guestLoginSubtitle = "Sign in to your member or admin account"
    override val guestNoResults = "No results"
    override val guestLoginToUse = "Login to use this"
    override val adminInfoBulkImportTitle = "Bulk import"
    override val adminInfoBulkImportSubtitle = "Bulk import is available in the web app only."
    // Phase 15 Part B: Synnera public ads & Brand Hub
    override val moreMenuSynnera = "Synnera"
    override val moreMenuSynneraSubtitle = "Brand hub, products, designs and offers"
    override val synneraSponsoredLabel = "Sponsored"
    override val synneraLearnMore = "Learn more"
    override val synneraDetails = "Details"
    override val synneraBrandHubUnavailable = "Content is currently unavailable."
    override val synneraBrandHubLoading = "Loading..."
    override val synneraContactWebsite = "Website"
    override val synneraContactWhatsApp = "WhatsApp"
    override val synneraContactCall = "Call"
    override val synneraOpenBrochureCd = "Open brochure"
    // Phase 16 Part A: Family and person photo upload
    override val photoSectionTitle = "Photo"
    override val photoChangeAction = "Change photo"
    override val photoUploadAction = "Upload photo"
    override val photoRemoveAction = "Remove photo"
    override val photoUploadingLabel = "Uploading photo..."
    override val photoRemovingLabel = "Removing photo..."
    override val photoUpdatedBanner = "Photo updated."
    override val photoRemovedBanner = "Photo removed."
    override val photoNoPhotoHint = "No photo added yet."
    override val photoRemoveConfirmTitle = "Remove photo?"
    override val photoRemoveConfirmMessage = "Are you sure you want to remove this photo?"
    override val photoErrAdminOnly = "Only admins can upload photos."
    override val photoErrInvalidType = "Please choose a JPEG, PNG or WEBP image."
    override val photoErrTooLarge = "Photo is too large. Choose a smaller image."
    override val photoErrUnavailable = "Upload is not available right now."
    override val photoErrUploadFailed = "Photo upload failed. Please try again."
    // Phase 16 Part B: Member relationship proposals
    override val moreMenuSuggestRelationship = "Suggest a relationship"
    override val moreMenuSuggestRelationshipSubtitle = "Suggest a family tree link for admin review"
    override val memberRelTitle = "Suggest a relationship"
    override val memberRelSubtitle = "Your suggestion will be reviewed by the admins before appearing in the tree."
    override val memberRelTypeLabel = "Relationship type"
    override val memberRelTypeParentChild = "Parent and child"
    override val memberRelTypeSpouse = "Spouse"
    override val memberRelParentLabel = "Parent"
    override val memberRelChildLabel = "Child"
    override val memberRelPerson1Label = "Person 1"
    override val memberRelPerson2Label = "Person 2"
    override val memberRelSearchPlaceholder = "Search by name..."
    override val memberRelSearchMinCharsHint = "Type at least 2 characters to search."
    override val memberRelSearchEmpty = "No matching people found."
    override val memberRelNoteLabel = "Note (optional)"
    override val memberRelNotePlaceholder = "Any helpful detail for the admins..."
    override val memberRelSubmitButton = "Submit suggestion"
    override val memberRelSubmitting = "Submitting..."
    override val memberRelSuccessMessage = "Thank you. Your suggestion will be reviewed by the admins and will appear in the tree only after approval."
    override val memberRelSuggestAnotherButton = "Suggest another"
    override val memberRelErrSelectBoth = "Please choose both people."
    override val memberRelErrDifferentPeople = "Choose two different people."
    override val memberRelErrDuplicate = "This relationship already exists or is already pending."
    override val memberRelRemovePersonCd = "Remove selected person"
    // Phase 17 Part A & B: Synnera Admin
    override val adminTileSynnera = "Synnera"
    override val adminTileSynneraSubtitle = "Quick ads, campaigns, ads, products, placements and analytics"
    override val synneraAdminTitle = "Synnera Admin"
    override val synneraTabQuickAd = "Quick Ad"
    override val synneraTabCampaigns = "Campaigns"
    override val synneraTabAds = "Ads"
    override val synneraTabProducts = "Products"
    override val synneraTabPlacements = "Placements"
    override val synneraTabAnalytics = "Analytics"
    override val synneraPlacementDirectoryBanner = "Directory banner"
    override val synneraPlacementBrandHub = "Brand hub"
    override val synneraPlacementBusinessSponsored = "Business sponsored card"
    override val synneraStatusAll = "All"
    override val synneraStatusDraft = "Draft"
    override val synneraStatusPendingReview = "Pending review"
    override val synneraStatusApproved = "Approved"
    override val synneraStatusScheduled = "Scheduled"
    override val synneraStatusPublished = "Published"
    override val synneraStatusPaused = "Paused"
    override val synneraStatusRejected = "Rejected"
    override val synneraStatusArchived = "Archived"
    override val synneraQuickStatusActive = "ACTIVE"
    override val synneraQuickStatusEnded = "ENDED"
    override val synneraQuickStatusStartsLater = "STARTS LATER"
    override val synneraQuickStatusOff = "OFF"
    override val synneraActionCreate = "Create"
    override val synneraActionEdit = "Edit"
    override val synneraActionSave = "Save"
    override val synneraActionApprove = "Approve"
    override val synneraActionPublish = "Publish"
    override val synneraActionSchedule = "Schedule"
    override val synneraActionPause = "Pause"
    override val synneraActionResume = "Resume"
    override val synneraActionReject = "Reject"
    override val synneraActionArchive = "Archive"
    override val synneraActionAds = "Ads"
    override val synneraActionRefresh = "Refresh"
    override val synneraActionAddSpecRow = "Add row"
    override val synneraQuickAdAddButton = "New Quick Ad"
    override val synneraQuickAdCreateTitle = "Create Quick Ad"
    override val synneraQuickAdEditTitle = "Edit Quick Ad"
    override val synneraQuickAdEmpty = "No quick ads yet."
    override val synneraQuickAdShowNow = "Show now"
    override val synneraQuickAdEndDateOptional = "End date (optional)"
    override val synneraQuickAdSavedLive = "Saved. The ad is live now. Reopen the Directory to see it."
    override val synneraQuickAdSavedOff = "Saved, but the ad is switched off."
    override val synneraQuickAdArchiveTitle = "Archive this ad?"
    override val synneraQuickAdArchiveMessage = "This ad will be archived and stop showing to users."
    override val synneraCampaignAddButton = "New Campaign"
    override val synneraCampaignCreateTitle = "Create Campaign"
    override val synneraCampaignEditTitle = "Edit Campaign"
    override val synneraCampaignEmpty = "No campaigns found."
    override val synneraCampaignSlugLabel = "Slug"
    override val synneraCampaignSlugHint = "e.g. diwali-offer-2026"
    override val synneraCampaignNameLabel = "Campaign name"
    override val synneraCampaignStatusLabel = "Status"
    override val synneraCampaignStartsAtLabel = "Starts at (optional)"
    override val synneraCampaignEndsAtLabel = "Ends at (optional)"
    override val synneraCampaignPriorityLabel = "Priority"
    override val synneraCampaignPlacementsLabel = "Placements"
    override val synneraCampaignEnabledLabel = "Enabled"
    override val synneraCampaignTransitionConfirmTitle = "Confirm action"
    override val synneraCampaignTransitionConfirmMessage = "Are you sure you want to update this campaign status?"
    override val synneraCampaignRejectReasonLabel = "Rejection reason (at least 5 characters)"
    override val synneraCampaignRejectReasonError = "Enter a reason of at least 5 characters."
    override val synneraAdAddButton = "New Ad"
    override val synneraAdCreateTitle = "Create Ad"
    override val synneraAdEditTitle = "Edit Ad"
    override val synneraAdEmpty = "No ads for this campaign yet."
    override val synneraAdSelectCampaignLabel = "Campaign"
    override val synneraAdNoCampaignsHint = "Create a campaign first."
    override val synneraAdFormatLabel = "Format"
    override val synneraAdFormatImage = "Image"
    override val synneraAdFormatText = "Text"
    override val synneraAdFormatProduct = "Product"
    override val synneraAdFormatOffer = "Offer"
    override val synneraAdTitleGuLabel = "Title (Gujarati)"
    override val synneraAdTitleEnLabel = "Title (English)"
    override val synneraAdBodyGuLabel = "Body (Gujarati)"
    override val synneraAdBodyEnLabel = "Body (English)"
    override val synneraAdCtaGuLabel = "Button text (Gujarati)"
    override val synneraAdCtaEnLabel = "Button text (English)"
    override val synneraAdImageUrlLabel = "Image link (optional)"
    override val synneraAdImageAltGuLabel = "Image alt text (Gujarati)"
    override val synneraAdImageAltEnLabel = "Image alt text (English)"
    override val synneraAdDestTypeLabel = "Destination type"
    override val synneraAdDestValueLabel = "Destination value"
    override val synneraAdDestBrandHub = "Brand hub"
    override val synneraAdDestWebsite = "Website"
    override val synneraAdDestWhatsApp = "WhatsApp"
    override val synneraAdDestPhone = "Phone"
    override val synneraAdDestProduct = "Product"
    override val synneraAdDestBrochure = "Brochure"
    override val synneraAdSortOrderLabel = "Sort order"
    override val synneraErrSlugInvalid = "Slug must use lowercase letters, digits, and single hyphens (e.g. diwali-offer-2026)."
    override val synneraErrNameRequired = "Name is required."
    override val synneraErrTitleRequired = "At least one title (Gujarati or English) is required."
    override val synneraErrPlacementRequired = "Select at least one placement."
    override val synneraErrEndBeforeStart = "End time must be after start time."
    override val synneraErrEndMustBeFuture = "End date must be in the future."
    override val synneraErrImageLinkInvalid = "The image link must be a direct image link (https://... ending in .jpg, .png or .webp, or an ImageKit link). A website page link will not work."
    override val synneraErrHttpsUrlInvalid = "URL must start with https://."
    override val synneraErrWhatsAppInvalid = "Enter 10 to 15 digits, or a link starting with https://wa.me/ or https://api.whatsapp.com/."
    override val synneraErrPhoneInvalid = "Enter an optional + followed by 10 to 15 digits."
    override val synneraErrDestValueRequired = "Destination value is required."
    override val synneraErrCategoryRequired = "Category is required."
    override val synneraErrInvalidJson = "Please enter a valid JSON object."
    override val synneraProductAddButton = "New Product"
    override val synneraProductCreateTitle = "Create Product"
    override val synneraProductEditTitle = "Edit Product"
    override val synneraProductEmpty = "No products yet."
    override val synneraProductNameEnLabel = "Name (English) *"
    override val synneraProductNameGuLabel = "Name (Gujarati)"
    override val synneraProductCategoryLabel = "Category *"
    override val synneraProductDescGuLabel = "Description (Gujarati)"
    override val synneraProductDescEnLabel = "Description (English)"
    override val synneraProductImageUrlLabel = "Primary image URL (https://)"
    override val synneraProductUrlLabel = "Product URL (https://)"
    override val synneraProductSpecsTitle = "Specifications"
    override val synneraProductSpecKeyLabel = "Key (e.g. Size)"
    override val synneraProductSpecValueLabel = "Value"
    override val synneraPlacementEmpty = "No placement settings found."
    override val synneraPlacementSettingsJsonLabel = "Settings JSON"
    override val synneraPlacementEditJsonAction = "Edit JSON"
    override val synneraPlacementDisableTitle = "Turn placement off?"
    override val synneraPlacementDisableMessage = "This stops showing ads in this place for everyone."
    override val synneraPlacementSavedBanner = "Placement settings saved."
    override val synneraAnalyticsAllCampaigns = "All campaigns"
    override val synneraAnalyticsCampaignLabel = "Campaign"
    override val synneraAnalyticsFromDate = "From date"
    override val synneraAnalyticsToDate = "To date"
    override val synneraAnalyticsEmpty = "No data for this period."
    override val synneraSavedBanner = "Saved."
    // Phase 17 Part C: Brand Hub Content Admin
    override val synneraTabDesigns = "Designs"
    override val synneraTabBrochures = "Brochures"
    override val synneraTabEducation = "Education"
    override val synneraTabBrand = "Brand"
    override val synneraBrandHubVisibilityNote = "Only items that are published AND enabled appear in the public Brand Hub."
    override val synneraPreviewBrandHubButton = "Preview Brand Hub"
    override val synneraActionHide = "Hide"
    override val synneraDesignAddButton = "New Design"
    override val synneraDesignCreateTitle = "Create Design"
    override val synneraDesignEditTitle = "Edit Design"
    override val synneraDesignEmpty = "No designs yet."
    override val synneraDesignImageUrlLabel = "Image URL (https://) *"
    override val synneraDesignCaptionGuLabel = "Caption (Gujarati)"
    override val synneraDesignCaptionEnLabel = "Caption (English)"
    override val synneraDesignCategoryLabel = "Category"
    override val synneraBrochureAddButton = "New Brochure"
    override val synneraBrochureCreateTitle = "Create Brochure"
    override val synneraBrochureEditTitle = "Edit Brochure"
    override val synneraBrochureEmpty = "No brochures yet."
    override val synneraBrochureTitleEnLabel = "Title (English) *"
    override val synneraBrochureTitleGuLabel = "Title (Gujarati)"
    override val synneraBrochureLanguageLabel = "Language"
    override val synneraBrochureLangGu = "Gujarati (gu)"
    override val synneraBrochureLangEn = "English (en)"
    override val synneraBrochureLangBoth = "Both (both)"
    override val synneraBrochureFileUrlLabel = "PDF or file link *"
    override val synneraBrochureOpenFileButton = "Open file"
    override val synneraEducationAddButton = "New Article"
    override val synneraEducationCreateTitle = "Create Education Article"
    override val synneraEducationEditTitle = "Edit Education Article"
    override val synneraEducationEmpty = "No education articles yet."
    override val synneraEducationSlugLabel = "Slug (e.g. how-to-choose-a-mattress) *"
    override val synneraEducationBodyGuLabel = "Body (Gujarati)"
    override val synneraEducationBodyEnLabel = "Body (English)"
    override val synneraBrandEmpty = "No brand settings found."
    override val synneraBrandKeyBrandName = "Brand name"
    override val synneraBrandKeyTagline = "Tagline"
    override val synneraBrandKeyAbout = "About text"
    override val synneraBrandKeyWebsite = "Website"
    override val synneraBrandKeyWhatsApp = "WhatsApp number"
    override val synneraBrandKeyPhone = "Phone"
    override val synneraBrandKeyPrimaryColor = "Primary color"
    override val synneraBrandKeyGoldColor = "Accent color"
    override val synneraBrandValueEnLabel = "English value"
    override val synneraBrandValueGuLabel = "Gujarati value"
    override val synneraBrandCardSaved = "Saved"
    override val synneraErrBrandImageUrlRequired = "Image URL is required and must start with https://."
    override val synneraErrBrochureFileUrlRequired = "PDF or file link is required and must start with https://."
    override val synneraErrTitleEnRequired = "English title is required."
    override val synneraErrBrandWhatsAppDigitsOnly = "Enter 10 to 15 digits only, or leave empty."
    override val synneraErrHexColorInvalid = "Color must be in #RRGGBB format (e.g. #330066)."
    // Phase 18 Part A: Trust Setup (Super Admin)
    override val trustTabSetup = "Setup"
    override val trustSetupSectionProfile = "Trust profile"
    override val trustSetupSectionTrustees = "Trustees"
    override val trustSetupSectionReports = "Reports"
    override val trustSetupSectionEducationFund = "Education fund"
    override val trustSetupSectionAidSettings = "Student aid settings"
    override val trustSetupSectionOfficers = "Officers"
    override val trustSetupSaved = "Saved"
    override val trustSetupSaveButton = "Save"
    override val trustSetupSaving = "Saving..."
    override val trustSetupUploadFileButton = "Upload file"
    override val trustSetupUploadingFile = "Uploading..."
    override val trustSetupFileTooLarge = "File must be 10 MB or smaller."
    override val trustSetupFileUnreadable = "Could not read the selected file."
    override val trustSetupCertificateUploaded = "Certificate uploaded"
    override val trustSetupProfileNameGu = "Trust name (Gujarati)"
    override val trustSetupProfileNameEn = "Trust name (English)"
    override val trustSetupProfileRegNo = "Registration no."
    override val trustSetupProfileRegDate = "Registration date"
    override val trustSetupProfileAddressGu = "Address (Gujarati)"
    override val trustSetupProfileAddressEn = "Address (English)"
    override val trustSetupProfilePanLast4 = "PAN last 4 characters"
    override val trustSetupProfile12aNo = "12A registration no."
    override val trustSetupProfile80gNo = "80G registration no."
    override val trustSetupProfile80gValidUntil = "80G valid until"
    override val trustSetupProfileCertLabel = "Certificate file (optional)"
    override val trustSetupErrPanLast4 = "PAN last 4 must be exactly 4 letters or digits."
    override val trustSetupTrusteeAddButton = "Add trustee"
    override val trustSetupTrusteeCreateTitle = "Add trustee"
    override val trustSetupTrusteeEditTitle = "Edit trustee"
    override val trustSetupTrusteeEmpty = "No trustees yet."
    override val trustSetupTrusteeInactiveChip = "Inactive"
    override val trustSetupTrusteeDeleteTitle = "Delete trustee?"
    override val trustSetupTrusteeDeleteMessage = "Are you sure you want to delete this trustee?"
    override val trustSetupTrusteeNameGu = "Display name (Gujarati) *"
    override val trustSetupTrusteeNameEn = "Display name (English) *"
    override val trustSetupTrusteeRoleKey = "Role *"
    override val trustSetupTrusteeRoleLabelGu = "Custom role label (Gujarati)"
    override val trustSetupTrusteeRoleLabelEn = "Custom role label (English)"
    override val trustSetupTrusteeTermStart = "Term start"
    override val trustSetupTrusteeTermEnd = "Term end"
    override val trustSetupTrusteePhonePublic = "Public phone, only with the trustee's consent"
    override val trustSetupTrusteeSortOrder = "Sort order"
    override val trustSetupTrusteeIsActive = "Active"
    override val trustSetupTrusteePhotoLabel = "Photo (optional)"
    override val trustSetupTrusteePhotoUploaded = "Photo uploaded"
    override val trustSetupRolePresident = "President"
    override val trustSetupRoleVicePresident = "Vice President"
    override val trustSetupRoleSecretary = "Secretary"
    override val trustSetupRoleJointSecretary = "Joint Secretary"
    override val trustSetupRoleTreasurer = "Treasurer"
    override val trustSetupRoleTrustee = "Trustee"
    override val trustSetupRoleOther = "Other"
    override val trustSetupErrNameGuEnRequired = "Both Gujarati and English names are required."
    override val trustSetupErrInvalidIndianPhone = "Please enter a valid 10-digit Indian mobile number."
    override val trustSetupReportAddButton = "Add report"
    override val trustSetupReportCreateTitle = "Add report"
    override val trustSetupReportEmpty = "No reports yet."
    override val trustSetupReportPublishedChip = "Published"
    override val trustSetupReportHiddenChip = "Hidden"
    override val trustSetupReportPublishButton = "Publish"
    override val trustSetupReportUnpublishButton = "Unpublish"
    override val trustSetupReportOpenFileButton = "Open file"
    override val trustSetupReportTitleGu = "Title (Gujarati) *"
    override val trustSetupReportTitleEn = "Title (English) *"
    override val trustSetupReportFyLabel = "Financial year (e.g. 2025-26) *"
    override val trustSetupReportTypeLabel = "Report type *"
    override val trustSetupReportFileLabel = "Report file (required) *"
    override val trustSetupReportTypeAudit = "Audit"
    override val trustSetupReportTypeAgm = "AGM minutes"
    override val trustSetupReportTypeCert = "Certificate"
    override val trustSetupReportTypeOther = "Other"
    override val trustSetupErrTitleGuEnRequired = "Both Gujarati and English titles are required."
    override val trustSetupErrInvalidFy = "Financial year must be in YYYY-YY format (e.g. 2025-26)."
    override val trustSetupErrReportFileRequired = "Please upload a report file."
    override val trustSetupEduFundNotSetUp = "Education fund is not set up yet"
    override val trustSetupEduPaymentTitle = "Payment details"
    override val trustSetupEduUpiId = "UPI ID"
    override val trustSetupEduUpiPayee = "UPI payee name"
    override val trustSetupEduBankName = "Bank name"
    override val trustSetupEduAccountName = "Account name"
    override val trustSetupEduAccountNo = "Account number"
    override val trustSetupEduIfsc = "IFSC code"
    override val trustSetupEduInstructionsGu = "Instructions (Gujarati)"
    override val trustSetupEduInstructionsEn = "Instructions (English)"
    override val trustSetupEduQrLabel = "UPI QR image (optional)"
    override val trustSetupEduQrUploaded = "QR image uploaded"
    override val trustSetupEduBasicsTitle = "Fund basics"
    override val trustSetupEduAnnualTarget = "Annual target (₹)"
    override val trustSetupEduDescGu = "Description (Gujarati)"
    override val trustSetupEduDescEn = "Description (English)"
    override val trustSetupEduImpactTitle = "Impact"
    override val trustSetupEduStudentsOutsideLabel = "Students helped outside the app"
    override val trustSetupErrInvalidIfsc = "IFSC must match 4 letters, 0, then 6 letters/digits (e.g. SBIN0001234)."
    override val trustSetupErrInvalidUpi = "UPI ID must look like name@bank."
    override val trustSetupErrInvalidAmount = "Please enter a valid number."
    override val trustSetupErrInvalidWholeNumber = "Enter a whole number (0 or greater)."
    override val trustSetupAidOpenSwitch = "Applications open"
    override val trustSetupAidMaxAmountLabel = "Maximum per application (₹)"
    override val trustSetupAidGuidelinesGu = "Guidelines (Gujarati)"
    override val trustSetupAidGuidelinesEn = "Guidelines (English)"
    override val trustSetupErrMaxAmountMin1 = "Maximum per application must be at least ₹1."
    override val trustSetupOfficersNote = "Use at least two different officers: one records and a second approves, because nobody can approve their own entry."
    override val trustSetupOfficersEmpty = "No trust officers assigned yet."
    override val trustSetupOfficerCanRecord = "Can record"
    override val trustSetupOfficerCanApprove = "Can approve"
    override val trustSetupOfficerPrivateData = "Private data"
    override val trustSetupOfficerRemoveAll = "Remove all"
    override val trustSetupOfficerRemoveTitle = "Remove officer permissions?"
    override val trustSetupOfficerRemoveMessage = "Are you sure you want to remove all trust officer permissions for this account?"
    override val trustSetupOfficerSearchTitle = "Add an officer"
    override val trustSetupOfficerSearchPlaceholder = "Search by name or member code..."
    override val trustSetupOfficerSearchHint = "Type at least 2 characters to search."
    override val trustSetupOfficerSearchEmpty = "No matching accounts found."
    override val trustSetupOfficerRoleTreasurer = "Treasurer"
    override val trustSetupOfficerRoleApprover = "Approver"
    // Phase 18 Part B: Donation Receipts
    override val trustReceiptButton = "Receipt"
    override val trustReceiptTitle = "Donation receipt"
    override val trustReceiptNoLabel = "Receipt no."
    override val trustReceiptDonorNameLabel = "Donor name"
    override val trustReceiptDonorPanLabel = "Donor PAN"
    override val trustReceiptFundNameLabel = "Fund name"
    override val trustReceiptAmountLabel = "Amount"
    override val trustReceiptPaidOnLabel = "Paid on"
    override val trustReceiptUtrLabel = "UTR"
    override val trustReceipt80gFormat = "The trust is registered under section 80G, No. %s"
    override val trustReceiptFooter = "This is a computer generated receipt."
    override val trustReceiptSharePdfButton = "Share as PDF"
    override val trustReceiptGeneratingPdf = "Generating PDF..."
    // PWA v1.6.9 Parity — Prompt 1: My Businesses, Taxonomy Form & Business Media Uploads
    override val commonCancel = "Cancel"
    override val commonClose = "Close"
    override val photoUploading = "Uploading..."
    override val photoErrSignInRequired = "Please sign in again"
    override val myBusinessesTitle = "My Businesses"
    override val myBusinessesSubtitle = "Manage your listings, edits & history"
    override val myBusinessesAddButton = "Add business"
    override val myBusinessesRefreshCd = "Refresh"
    override val myBusinessesEmpty = "You have not added any business yet"
    override val myBusinessesStatusPending = "Awaiting approval"
    override val myBusinessesStatusLive = "Published"
    override val myBusinessesStatusRejected = "Rejected"
    override val myBusinessesStatusArchived = "Archived"
    override val myBusinessesEditAwaitingPill = "Edit awaiting approval"
    override val myBusinessesRejectionReasonLabel = "Reason"
    override val myBusinessesNewMediaCaption = "New media shown after approval"
    override val myBusinessesEditButton = "Edit"
    override val myBusinessesHistoryButton = "History"
    override val myBusinessesHistoryEmpty = "No history recorded yet"
    override val myBusinessesDeleteButton = "Delete"
    override val myBusinessesDeleteTitle = "Delete business?"
    override fun myBusinessesDeleteMessage(name: String) =
        "Archive \"$name\"? It will no longer appear in the directory."
    override val myBusinessesEditSubmittedBanner =
        "Your changes were submitted for admin approval. The new logo, photos and details go live once approved."
    override val businessFormActivitiesLabel = "Business Activities (select all that apply)"
    override val businessErrActivitiesRequired = "Select at least one activity"
    override val businessFormExistingSuffix = "existing"
    override val businessFormSubCategoryOther = "Other"
    override val businessFormSubCategoryOtherHint = "Enter sub-category"
    override val businessFormWorkLocationLabel = "Work location"
    override val businessFormLogoLabel = "Logo"
    override val businessFormChooseLogo = "Choose logo"
    override val businessFormRemoveMedia = "Remove"
    override val businessFormPhotosLabel = "Photos"
    override val businessFormAddPhotos = "Add photos"
    override val businessErrMaxPhotos = "Maximum 5 photos"

    // Member own profile photo & Account profile (Prompt 2 Part 1)
    override val accountProfilePhotoButton = "Profile photo"
    override val accountProfilePhotoHint = "JPEG, PNG or WebP, up to 5 MB"
    override val accountNoLinkedPerson = "No verified Person record is linked to this account."
    override val accountCorrectionRequestNote = "To change these details, send a correction request."
    override val accountRemovePhotoTitle = "Remove profile photo?"
    override val accountRemovePhotoMessage = "Your profile photo will be removed from your account and directory profile."
    override val accountFieldPersonId = "Person ID"
    override val accountFieldName = "Name"
    override val accountFieldFatherName = "Father name"
    override val accountFieldSubCaste = "Sub-caste"
    override val accountFieldFamilyId = "Family ID"
    override val accountFieldMobiles = "Mobile numbers"
    override val accountFieldAddress = "Address"
    override val accountFieldArea = "Area"
    override val accountFieldCityVillage = "City / Village"
    override val accountFieldLoginId = "Login ID"

    // Event, Trust & Synnera image uploads (Prompt 2 Part 2)
    override val eventFormChooseCoverImage = "Choose cover image"
    override val trustSetupUploadImageButton = "Upload image"
    override val synneraUploadImageButton = "Upload image"
    override val synneraPasteImageUrlHint = "Or paste direct https:// image URL"

    // Business moderation parity, City moderators & Save bookmark (Prompt 3)
    override val adminBusinessOwnerChangesBanner =
        "Owner submitted changes for approval. The public listing stays unchanged until you approve."
    override val adminBusinessApproveOwnerChanges = "Approve owner changes"
    override val adminBusinessApproveOwnerEditDialogTitle = "Approve owner changes?"
    override val adminBusinessApproveOwnerEditDialogMessage =
        "The submitted changes will immediately go live on the public business listing."
    override val adminBusinessOwnerChangesApproved = "Owner changes approved and published."
    override val adminBusinessRejectOwnerChanges = "Reject staged edit"
    override val adminBusinessRejectOwnerEditDialogTitle = "Reject staged edit?"
    override val adminBusinessRejectOwnerEditDialogMessage =
        "The approved listing stays intact and public. The owner will see this reason."
    override val adminBusinessOwnerChangesRejected = "Staged edit rejected. The live listing remains public."
    override val adminBusinessChangedFieldsTitle = "Submitted changes"
    override val adminBusinessMediaRemoved = "Removed"
    override val adminTileCityModerators = "City moderators"
    override val adminTileCityModeratorsSubtitle = "Assign sub-admins to moderate businesses by city"
    override val cityModeratorsTitle = "City moderators"
    override val cityModeratorsAddButton = "Add moderator"
    override val cityModeratorsAddTitle = "Assign city moderator"
    override val cityModeratorsEmpty = "No city moderators assigned yet."
    override val cityModeratorsPickSubAdminLabel = "Select sub-admin *"
    override val cityModeratorsSearchSubAdminHint = "Search sub-admin..."
    override val cityModeratorsNoSubAdmins = "No sub-admins found."
    override val cityModeratorsCityLabel = "City *"
    override val cityModeratorsCityHint = "e.g. ahmedabad"
    override val cityModeratorsErrSubAdminRequired = "Please select a sub-admin."
    override val cityModeratorsErrCityRequired = "Please enter a city."
    override val cityModeratorsSavedBanner = "City moderator assignment saved."
    override val cityModeratorsDeleteTitle = "Remove assignment?"
    override fun cityModeratorsDeleteMessage(name: String, city: String) =
        "Remove city moderator assignment for \"$name\" in \"$city\"?"
    override val cityModeratorsDeleteButton = "Remove"
    override val cityModeratorsDeletedBanner = "City moderator assignment removed."
    override val businessDetailSaveCd = "Save business"
    override val businessDetailUnsaveCd = "Unsave business"

    // Push notifications (FCM)
    override val pushPermissionRationaleTitle = "Enable notifications"
    override val pushPermissionRationaleMessage =
        "Allow notifications to receive timely event reminders, new community events, and important updates."
    override val pushPermissionAllowButton = "Allow"
    override val pushPermissionNotNowButton = "Not now"
    override val pushSectionTitle = "Notifications"
    override val pushMasterToggleTitle = "Push notifications"
    override val pushMasterToggleSubtitle = "Receive community alerts on this device"
    override val pushTypeEventReminder = "Event reminders"
    override val pushTypeEventPublished = "New events"
    override val pushTypeEventUpdatedCritical = "Important event changes"
    override val pushTypeEventInvitation = "Invitations"
    override val pushTypeEventCoOrganizer = "Co-organizer requests"
    override val pushCancelledAlwaysOnNote = "Event cancellation alerts are always delivered and cannot be muted."
    override val errorLoginOriginNotAllowed =
        "Server configuration problem. Please contact the system admin."
    // Step 1 V1.9.1 auth & password management
    override val sessionEndedBannerMessage = "Your session has ended."
    override val sessionEndedSignInAction = "Sign in"
    override val dismissCd = "Dismiss"
    override val errorLoginGeneric = "Invalid credentials or unable to sign in. Please try again."
    override val memberForgotPasswordHint = "Forgot password? Ask your admin to reset your password."
    override val forgotPasswordButton = "Forgot password?"
    override val forgotPasswordDialogTitle = "Reset password"
    override val forgotPasswordDialogSubtitle = "Enter your admin email. If an account exists, a password reset link will be sent."
    override val forgotPasswordSendButton = "Send reset link"
    override val forgotPasswordSendingLabel = "Sending..."
    override val forgotPasswordNeutralSuccess = "If an admin account exists for that email, a password reset link has been sent."
    override val setNewPasswordTitle = "Set new password"
    override val setNewPasswordSubtitle = "Choose a strong new password for your account."
    override val currentPasswordLabel = "Current password"
    override val newPasswordLabel = "New password"
    override val confirmNewPasswordLabel = "Confirm new password"
    override val passwordPolicyHint = "Password must be 10–128 characters."
    override val setNewPasswordSubmit = "Save new password"
    override val setNewPasswordSaving = "Saving..."
    override val setNewPasswordSuccess = "Your password has been updated successfully."
    override val setNewPasswordErrorGeneric = "Could not update password. Please try again."
    override val errorPasswordLengthRange = "Password must be between 10 and 128 characters."
    override val errorPasswordMismatch = "New password and confirmation do not match."
    override val errorCurrentPasswordRequired = "Please enter your current password."
    override val moreMenuChangePassword = "Change password"
    override val moreMenuChangePasswordSubtitle = "Update your account password"
    override val changePasswordTitle = "Change password"
    override val changePasswordSubtitle = "Confirm your current password, then choose a new password."
    override val changePasswordSubmit = "Update password"
    override val changePasswordSaving = "Updating..."
    override val changePasswordSuccess = "Password changed successfully."
    override val changePasswordErrorGeneric = "Could not change password. Please check your current password and try again."
    override val recoveryLinkInvalidError = "This password reset link is invalid or has expired."
    // Step 2 V1.10.2 navigation, share, deep links & image viewer
    override val tabSynnera = "Synnera"
    override val tabDashboard = "Dashboard"
    override val moreGroupCommunity = "Community"
    override val moreGroupMyTools = "My tools"
    override val moreGroupPreferences = "Preferences"
    override val moreMenuEvents = "Events"
    override val moreMenuEventsSubtitle = "Community events and RSVPs"
    override val moreMenuFamilyTree = "Family Tree"
    override val moreMenuFamilyTreeSubtitle = "Open your family tree"
    override val moreMenuCorrections = "Correction requests"
    override val moreMenuCorrectionsSubtitle = "Review family edits and relationship suggestions"
    override val moreMenuSynneraAdmin = "Synnera Admin"
    override val moreMenuSynneraAdminSubtitle = "Manage Synnera hub, banners and content"
    override val moreMenuSettings = "Settings"
    override val moreMenuSettingsSubtitle = "Global app and community settings"
    override val sharedLinkUnavailable = "This shared link is unavailable"
    override val shareFromAppFooter = "Shared from Ajmeri Community app"
    override val imageViewerCloseCd = "Close image"
    override val imageViewerTitle = "Photo"
    // Step 3 Synnera native hub UI labels
    override val synneraSectionAbout = "About"
    override val synneraSectionProducts = "Products"
    override val synneraSectionEducation = "Manufacturing & Capabilities"
    override val synneraSectionDesigns = "Designs"
    override val synneraSectionOffers = "Offers"
    override val synneraSectionBrochures = "Brochures"
    override val synneraSectionContact = "Contact"
    override val synneraProductAllProducts = "All products"
    override val synneraProductMoreOnWebsite = "More on Synnera website"
    override val synneraProductFeaturesTitle = "Features"
    override val synneraEducationManufacturingFallback = "Manufacturing"
    override val synneraEducationCapabilitiesFallback = "Capabilities"

    // Step 4: Events family picker & digital invitation card
    override val eventFamilyPickerSearchHint = "Search by name or family code..."
    override val eventFamilyPickerAllSubCastes = "All sub-castes"
    override val eventFamilyPickerAllVillages = "All villages/cities"
    override val eventFamilyPickerShowMore = "Show more"
    override val eventFamilyPickerSelectedCountFormat = "%d selected"
    override val eventFamilyPickerDone = "Done"
    override val eventRsvpNoteCounterFormat = "%d/200"
    override val eventInvitationAction = "Invitation card"
    override val eventInvitationTitle = "Digital Invitation Card"
    override val eventInvitationLanguageLabel = "Card language"
    override val eventInvitationTemplateLabel = "Template"
    override val eventInvitationSuggestedBadge = "Suggested"
    override val eventInvitationHostLabel = "Host name"
    override val eventInvitationHostHint = "Enter host or family name"
    override val eventInvitationGreetingLabel = "Greeting"
    override val eventInvitationHijriToggle = "Show approximate Hijri date"
    override val eventInvitationHijriLabel = "Hijri date (approx.)"
    override val eventInvitationShareButton = "Share card"
    override val eventInvitationSaveButton = "Save to device"
    override val eventInvitationSavedFeedback = "Invitation card saved to device."
    override val eventInvitationErrorFeedback = "Could not save or share invitation card."
    override val eventInvitationRenderingLabel = "Rendering card..."
    override val eventInvitationPreviewCd = "Invitation card preview"
    override val eventInvitationNoUploadHint = "Generated on your device only — never uploaded anywhere."

    // Step 6A: Dashboard total_persons, Archive accounts lifecycle tab, Sub-Admin password management
    override val adminStatTotalPersons = "Total persons"
    override val archiveTabMemberAccounts = "Member accounts / Sub-Admins"
    override val archiveAccountsEmptyTitle = "No archived accounts"
    override val archiveAccountsEmptyMessage = "Archived member accounts and removed Sub-Admin roles will appear here."
    override val archiveAccountsArchiveButton = "Archive account / role"
    override val archiveAccountsPickerTitle = "Select account to archive"
    override val archiveAccountsPickerSubtitle = "Archive a member account or remove a Sub-Admin role."
    override val archiveAccountsPickerEmpty = "No active member or Sub-Admin accounts found."
    override val archiveAccountsKindMember = "Member account"
    override val archiveAccountsKindSubAdmin = "Sub-Admin role"
    override val archiveAccountsSavedAssignmentsFormat = "%d assignments saved"
    override val archiveAccountsActionArchive = "Archive"
    override val archiveAccountsActionRemoveRole = "Remove role"
    override val archiveAccountsActionRestore = "Restore"
    override val archiveAccountsActionPurge = "Delete permanently"
    override val archiveAccountsConfirmArchiveMemberTitle = "Archive member account?"
    override val archiveAccountsConfirmArchiveMemberMessage = "Archiving a Member disables login but keeps all directory data."
    override val archiveAccountsConfirmRemoveSubAdminTitle = "Remove Sub-Admin role?"
    override val archiveAccountsConfirmRemoveSubAdminMessage = "Removing a Sub-Admin role keeps the person as a normal member and saves assignments for restore."
    override val archiveAccountsConfirmRestoreTitle = "Restore archive?"
    override val archiveAccountsConfirmRestoreMemberMessage = "This member account login will be re-enabled."
    override val archiveAccountsConfirmRestoreSubAdminMessage = "This Sub-Admin role and its saved assignments will be restored."
    override val archiveAccountsConfirmPurgeTitle = "Permanently delete archive?"
    override val archiveAccountsConfirmPurgeMemberMessage = "Permanently deleting a Member archive removes only the login and profile. Directory data stays intact."
    override val archiveAccountsConfirmPurgeSubAdminMessage = "Permanently deleting a Sub-Admin role archive only closes the archive record. The member account and directory data are not deleted."
    override val archiveAccountsArchivedBanner = "Archive completed."
    override val archiveAccountsRestoredBanner = "Account / role restored."
    override val archiveAccountsPurgedBanner = "Archive record permanently deleted."
    override val archiveAccountsServerCodeFormat = "Code: %s"
    override val archiveAccountsSelfHint = "You cannot archive your own account."

    override val moreMenuMemberPasswords = "Member password management"
    override val moreMenuMemberPasswordsSubtitle = "Reset passwords for members in your scope"
    override val subAdminPwdScreenTitle = "Member password management"
    override val subAdminPwdSearchHint = "Search by name, login ID, or code..."
    override val subAdminPwdEmptyTitle = "No members found"
    override val subAdminPwdEmptyMessage = "No member accounts in your scope are available for password reset."
    override val subAdminPwdResetAction = "Reset password"
    override val subAdminPwdDialogTitle = "Reset member password"
    override val subAdminPwdModeManual = "Manual password"
    override val subAdminPwdModeGenerate = "Server-generated"
    override val subAdminPwdGenerateHint = "The server will generate a secure password and show it here once."
    override val subAdminPwdMinLengthHint = "Minimum 10 characters required."
    override val subAdminPwdSubmitButton = "Reset"
    override val subAdminPwdRevealTitle = "New password (shown once)"
    override val subAdminPwdRevealWarning = "This password is shown only once. Copy and share it securely with the member before closing."
    override val subAdminPwdRevealSecureNote = "Screenshots are blocked while this dialog is open."
    override val subAdminPwdCopyButton = "Copy"
    override val subAdminPwdCopiedMessage = "Password copied."
    override val subAdminPwdDoneButton = "Close"
    override val subAdminPwdResetSuccessBanner = "Password reset successfully."

    // Step 6B: Family -> Tree picker & CSV Bulk Import
    override val familyTreePickerTitle = "Whose tree?"
    override val familyTreePickerSubtitle = "Select a family member to open their tree."
    override val familyTreeEmptyPeopleMessage = "No visible people are linked to this family yet. Add the head as a person first."
    override val familyTreeMarkerHead = "Head"
    override val familyTreeMarkerDeceased = "Deceased"
    override val familyTreeLoadingPeople = "Loading family members..."

    override val adminTileBulkImport = "Bulk import (CSV)"
    override val adminTileBulkImportSubtitle = "Validate and import multiple family records from a CSV file"
    override val bulkImportScreenTitle = "Bulk import"
    override val bulkImportPickCsvButton = "Pick CSV file"
    override val bulkImportFormatNote = "CSV is supported to keep the app lightweight (XLSX is omitted to avoid heavy dependencies). In Excel, use \"Save as CSV (UTF-8)\"."
    override val bulkImportColumnsHint = "Columns: head_name_gu, head_name_en, father_name_gu, father_name_en, sub_caste_gu, sub_caste_en, village_city_gu, village_city_en, area_gu, area_en, address_gu, address_en, home_map_url, mobile_number"
    override val bulkImportSummaryFormat = "%d rows parsed"
    override val bulkImportValidChipFormat = "Valid: %d"
    override val bulkImportInvalidChipFormat = "Invalid: %d"
    override val bulkImportDuplicateWarningFormat = "Duplicates: %d"
    override val bulkImportRowNumberFormat = "Row %d"
    override val bulkImportConfirmDuplicatesLabel = "Confirm import even if duplicates are found"
    override val bulkImportSubmitButtonFormat = "Import %d valid rows"
    override val bulkImportConfirmTitle = "Confirm bulk import"
    override val bulkImportConfirmMessageFormat = "%d valid family records will be sent to the server. Invalid rows will be skipped."
    override val bulkImportConfirmAction = "Import"
    override val bulkImportResultTitle = "Import summary"
    override val bulkImportResultCreatedFormat = "Created: %d"
    override val bulkImportResultSkippedFormat = "Skipped: %d"
    override val bulkImportResultDuplicatesFormat = "Duplicates: %d"
    override val bulkImportResultFailedFormat = "Failed: %d"
    override val bulkImportEmptyFileError = "The selected CSV file is empty or has no data rows."
    override val bulkImportNoValidRowsError = "There are no valid rows to import."
    override val bulkImportReadError = "Could not read the selected CSV file."
    override val bulkImportResetButton = "Pick another file"
    override val bulkImportErrMissingHeadName = "head_name_gu or head_name_en is required."
    override val bulkImportErrInvalidMapUrl = "home_map_url must start with https://."
    override val bulkImportErrInvalidMobile = "Invalid mobile number."
    override val bulkImportWarnPossibleDuplicate = "Possible duplicate in file"

    // Step 7: Community Rules reader & management
    override val communityRulesTitle = "Community Rules"
    override val communityRulesSubtitle = "Sunni Muslim Ajmeri Pinjara Samaj — Constitution & Community Rules"
    override val communityRulesMenuSubtitle = "Read constitution, sections, and clauses"
    override val communityRulesMembersOnlyNotice = "This rulebook is available to signed-in community members."
    override val communityRulesLoginButton = "Log in"
    override val communityRulesSearchHint = "Search sections or clauses..."
    override val communityRulesEmptySearch = "No matching rules found."
    override val communityRulesEmptyContent = "No published rules are available right now."
    override val communityRulesClauseCountFormat = "%d clauses"
    override val communityRulesCopyCd = "Copy clause"
    override val communityRulesCopiedMessage = "Clause copied."
    override val communityRulesShareCd = "Share rules"
    override val communityRulesDisclaimer = "These rules are displayed as published under the official constitution and approved resolutions of the Sunni Muslim Ajmeri Pinjara Samaj. Updates take effect only when published by authorized administrators."
    override val communityRulesLoading = "Loading community rules..."
    override val communityRulesErrorTitle = "Could not load community rules"
    override val communityRulesLangGujarati = "ગુજરાતી"
    override val communityRulesLangEnglish = "English"

    override val adminTileCommunityRules = "Community Rules Management"
    override val adminTileCommunityRulesSubtitle = "Manage sections, clauses, visibility, and permissions"
    override val rulesAdminTitle = "Community Rules Management"
    override val rulesAdminTabContent = "Content"
    override val rulesAdminTabPermissions = "Sub Admin Permissions"
    override val rulesAdminTabHistory = "History"
    override val rulesAdminVisibilityLabel = "Rulebook visibility"
    override val rulesAdminVisibilityEveryone = "Everyone"
    override val rulesAdminVisibilityMembers = "Members only"
    override val rulesAdminVisibilitySaved = "Visibility updated."
    override val rulesAdminSectionsTitle = "Sections"
    override val rulesAdminClausesTitle = "Clauses"
    override val rulesAdminAddSection = "Add section"
    override val rulesAdminEditSection = "Edit section"
    override val rulesAdminAddClause = "Add clause"
    override val rulesAdminEditClause = "Edit clause"
    override val rulesAdminArchiveAction = "Archive"
    override val rulesAdminRestoreAction = "Restore"
    override val rulesAdminStatusPublished = "Published"
    override val rulesAdminStatusArchived = "Archived"
    override val rulesAdminNoSections = "No sections yet."
    override val rulesAdminSelectSectionHint = "Select a section above to view its clauses."
    override val rulesAdminNoClauses = "No clauses in this section yet."
    override val rulesAdminTitleGuLabel = "Title (Gujarati) *"
    override val rulesAdminTitleEnLabel = "Title (English) *"
    override val rulesAdminContentGuLabel = "Content (Gujarati) *"
    override val rulesAdminContentEnLabel = "Content (English) *"
    override val rulesAdminSortOrderLabel = "Sort order"
    override val rulesAdminSaveButton = "Save & publish"
    override val rulesAdminSectionSaved = "Section saved and published."
    override val rulesAdminClauseSaved = "Clause saved and published immediately."
    override val rulesAdminArchivedSuccess = "Archived."
    override val rulesAdminRestoredSuccess = "Restored and published."
    override val rulesAdminValidationTitlesRequired = "Both Gujarati and English titles are required."
    override val rulesAdminValidationClauseFieldsRequired = "Gujarati and English titles and content are required."
    override val rulesAdminValidationSortOrderInvalid = "Enter a valid whole number for sort order."
    override val rulesAdminArchiveConfirmTitle = "Archive this item?"
    override val rulesAdminArchiveConfirmMessage = "This will hide it from readers until restored."
    override val rulesAdminRestoreConfirmTitle = "Restore this item?"
    override val rulesAdminRestoreConfirmMessage = "This will publish it again in the rulebook."
    override val rulesAdminReadOnlyNote = "Both Access and Publish permissions are required for Sub-Admins to modify content."

    override val rulesPermExplanationNote = "Without both 'Access' and 'Publish changes directly', a Sub-Admin cannot add, edit, archive, or restore content."
    override val rulesPermSelectSubAdminLabel = "Select Sub-Admin"
    override val rulesPermNoSubAdmins = "No active Sub-Admins found."
    override val rulesPermAccess = "Access to Rules Management"
    override val rulesPermAddSections = "Add sections"
    override val rulesPermEditSections = "Edit sections"
    override val rulesPermDeleteSections = "Archive / restore sections"
    override val rulesPermAddClauses = "Add clauses"
    override val rulesPermEditClauses = "Edit clauses"
    override val rulesPermDeleteClauses = "Archive / restore clauses"
    override val rulesPermReorder = "Reorder"
    override val rulesPermPublish = "Publish changes directly"
    override val rulesPermViewHistory = "View history"
    override val rulesPermSaveButton = "Save permissions"
    override val rulesPermRevokeButton = "Revoke"
    override val rulesPermRevokeConfirmTitle = "Revoke permissions?"
    override val rulesPermRevokeConfirmMessage = "All Rules Management permissions for this Sub-Admin will be removed."
    override val rulesPermSavedMessage = "Permissions saved."
    override val rulesPermRevokedMessage = "Permissions revoked."
    override val rulesPermValidationAccessRequired = "Access to Rules Management must be enabled when other permissions are granted."

    override val rulesHistoryRevisionsTitle = "Revisions"
    override val rulesHistoryAuditLogsTitle = "Audit logs"
    override val rulesHistoryEmptyRevisions = "No revisions recorded yet."
    override val rulesHistoryEmptyAuditLogs = "No audit logs recorded yet."
    override val rulesHistoryRestoreRevisionAction = "Restore this revision"
    override val rulesHistoryRestoreConfirmTitle = "Restore this revision?"
    override val rulesHistoryRestoreConfirmMessage = "The previous data will be restored and published. Current sort order will be preserved."
    override val rulesHistoryRevisionRestored = "Revision restored and published."
    override val rulesHistoryChangedByFormat = "Changed by: %s"
    override val rulesHistoryEntitySection = "Section"
    override val rulesHistoryEntityClause = "Clause"

    // Step 8: Community Group Chat (English)
    override val tabChat = "Chat"
    override val chatScreenTitle = "Community Chat"
    override val chatChannelAnnouncements = "Announcements"
    override val chatChannelGeneral = "General Chat"
    override val chatAnnouncementsReadOnlyNote = "Only admins can post in this channel."
    override val chatComposerHint = "Write a message..."
    override val chatComposerHintEdit = "Edit message..."
    override val chatSendCd = "Send message"
    override val chatAttachImageCd = "Attach image"
    override val chatPickGallery = "Choose from gallery"
    override val chatTakePhoto = "Take photo"
    override val chatRecordVoiceCd = "Record voice note"
    override val chatStopRecordingCd = "Stop recording and send"
    override val chatCancelRecordingCd = "Cancel recording"
    override val chatVoiceRecordingLabel = "Recording"
    override val chatVoiceMaxReached = "Voice note must be 60 seconds or less."
    override val chatVoicePlayCd = "Play voice note"
    override val chatVoicePauseCd = "Pause voice note"
    override val chatVoiceNoteLabel = "Voice note"
    override val chatImageMessageLabel = "Photo"
    override val chatUrgentNoticeLabel = "Urgent Notice"
    override val chatUrgentNoticeButton = "Urgent Notice"
    override val chatPinnedStripTitle = "Pinned messages"
    override val chatLoadOlderAction = "Load older messages"
    override val chatEmptyMessages = "No messages yet. Start the conversation!"
    override val chatLoadingMessages = "Loading messages..."
    override val chatUploadingMedia = "Uploading media..."
    override val chatConnectionLost = "Live connection lost."
    override val chatReconnectAction = "Reconnect"
    override val chatAdminBadge = "Admin"
    override val chatEditedLabel = "edited"
    override val chatDeletedPlaceholder = "This message was deleted."
    override val chatReplyingToLabel = "Replying to:"
    override val chatEditingLabel = "Editing message"
    override val chatCancelAction = "Cancel"
    override val chatSaveAction = "Save"
    override val chatCopyTextAction = "Copy text"
    override val chatCopiedToast = "Copied."
    override val chatReplyAction = "Reply"
    override val chatEditAction = "Edit"
    override val chatDeleteAction = "Delete"
    override val chatDeleteEveryoneAction = "Delete for everyone"
    override val chatReportAction = "Report"
    override val chatPinAction = "Pin"
    override val chatUnpinAction = "Unpin"
    override val chatMute24hAction = "Mute 24h"
    override val chatMute7dAction = "Mute 7d"
    override val chatUnmuteAction = "Unmute"
    override val chatMuteReasonHint = "Reason (optional)"
    override val chatMuteConfirmTitle = "Mute this member?"
    override val chatMutedBannerFormat = "You are muted until %s and cannot post."
    override val chatSlowModeCountdownFormat = "Slow mode: wait %d s before sending again."
    override val chatSlowModeLabel = "Slow mode"
    override val chatSlowModeOff = "Off"
    override val chatSlowModeSecondsFormat = "%ds"
    override val chatReportDialogTitle = "Report message"
    override val chatReportReasonHint = "Describe why you are reporting this message"
    override val chatReportSubmitAction = "Submit report"
    override val chatReportSubmittedToast = "Report sent to admins."
    override val chatDeleteConfirmTitle = "Delete message?"
    override val chatDeleteConfirmMessage = "This message will be replaced with a deleted placeholder and its media will be removed."
    override val chatModerationTitle = "Moderation"
    override val chatModerationOpenCd = "Open moderation sheet"
    override val chatModerationTabReports = "Reports"
    override val chatModerationTabMutes = "Mutes"
    override val chatModerationTabSlowMode = "Slow mode"
    override val chatModerationNoReports = "No pending reports."
    override val chatModerationNoMutes = "No members are currently muted."
    override val chatModerationDismissAction = "Dismiss"
    override val chatModerationReviewedAction = "Mark reviewed"
    override val chatModerationDeleteMsgAction = "Delete message"
    override val chatModerationReportReasonPrefix = "Reason:"
    override val chatModerationMutedUntilFormat = "Muted until %s"
    override val chatNoticeCreateTitle = "New Urgent Notice"
    override val chatNoticeEditTitle = "Edit Urgent Notice"
    override val chatNoticeCorrectedBadge = "Corrected"
    override val chatNoticeResolvedBadge = "Resolved"
    override val chatNoticeExpiredBadge = "Expired"
    override val chatNoticeResolveAction = "Mark Resolved"
    override val chatNoticeEditAction = "Edit Notice"
    override val chatNoticeCallAction = "Call"
    override val chatNoticeOpenMapAction = "Open Map"
    override val chatNoticePublishAction = "Publish Notice"
    override val chatNoticeCatMayyat = "Mayyat / Janaza"
    override val chatNoticeCatZiyarat = "Ziyarat / Chehlum"
    override val chatNoticeCatMeeting = "Samaj Meeting"
    override val chatNoticeCatBlood = "Urgent Blood"
    override val chatNoticeSubtypeZiyarat = "Ziyarat"
    override val chatNoticeSubtypeChehlum = "Chehlum"
    override val chatNoticeDeceasedName = "Deceased Name *"
    override val chatNoticeMarhumName = "Marhum Name *"
    override val chatNoticeAge = "Age"
    override val chatNoticeFatherHusbandName = "Father / Husband Name"
    override val chatNoticeAreaVillage = "Area / Village"
    override val chatNoticeJanazaTime = "Janaza Time"
    override val chatNoticeNamazPreset = "Namaz Preset"
    override val chatNoticeNamazZohar = "Zohar"
    override val chatNoticeNamazAsar = "Asar"
    override val chatNoticeNamazMaghrib = "Maghrib"
    override val chatNoticeNamazCustom = "Custom"
    override val chatNoticeKabrastan = "Kabrastan"
    override val chatNoticeHomeAddress = "Home Address"
    override val chatNoticeEventDate = "Event Date"
    override val chatNoticeTimeWindow = "Time Window"
    override val chatNoticeVenue = "Venue"
    override val chatNoticeMeetingTitle = "Meeting Title *"
    override val chatNoticeAgenda = "Agenda"
    override val chatNoticeTargetAudience = "Target Audience"
    override val chatNoticeAudienceAll = "All members"
    override val chatNoticeAudienceKarobari = "Karobari"
    override val chatNoticeAudienceYouth = "Youth"
    override val chatNoticeMeetingDate = "Meeting Date"
    override val chatNoticeMeetingTime = "Meeting Time"
    override val chatNoticePatientName = "Patient Name *"
    override val chatNoticeBloodGroup = "Blood Group *"
    override val chatNoticeHospitalName = "Hospital Name"
    override val chatNoticeHospitalCity = "Hospital City"
    override val chatNoticeUnitsRequired = "Units Required"
    override val chatNoticeNoteGu = "Note (Gujarati)"
    override val chatNoticeNoteEn = "Note (English)"
    override val chatNoticeMapUrl = "Google Maps Link (https://)"
    override val chatNoticeContactPhone = "Contact Phone (enter manually)"
    override val chatNoticeContactLabel = "Contact Label / Name"
    override val chatNoticeShowPhoneConsent = "Consent granted to display contact phone"
    override val chatNoticeConsentHelper = "Phone numbers are never auto-filled from the directory. Call is shown only with explicit consent while the notice is active."
    override val chatMicRationaleTitle = "Microphone Permission"
    override val chatMicRationaleMessage = "Microphone access is required to record a voice note."
    override val chatMicPermissionDenied = "Microphone permission was denied. Enable it in Settings to record voice notes."
    override val chatErrActiveMemberRequired = "Active membership is required to use chat."
    override val chatErrAccountSuspended = "Your account is suspended and cannot post messages."
    override val chatErrMuted = "You are muted and cannot post right now."
    override val chatErrSlowMode = "Slow mode is active. Please wait a few seconds before sending again."
    override val chatErrEditWindowExpired = "The 15-minute edit window has expired."
    override val chatErrAdminOnly = "Only admins can perform this action or post in this channel."
    override val chatErrOnlyOwnMessages = "You can only edit your own messages."
    override val chatErrTextOnlyEdit = "Only text messages can be edited."
    override val chatErrImageType = "Only JPEG, PNG, or WebP images are supported."
    override val chatErrImageTooLarge = "Image must be 5 MB or smaller."
    override val chatErrVoiceTooLarge = "Voice note must be 1 MB or smaller."
    override val chatErrVoiceDuration = "Voice note must be between 1 and 60 seconds."
    override val chatErrImageKitUnavailable = "Media upload service (ImageKit) is unavailable right now. Please try again shortly."
    override val chatErrMessageTooLong = "Message is too long (max 2000 characters)."
    override val chatErrNoticeRequiredFields = "Please fill in all required fields."
    override val chatErrGeneric = "Could not complete chat action. Please try again."
    override val chatDefaultMemberName = "Member"
    override val chatMessageActionsTitle = "Message options"
    override val chatDeleteOwnDone = "Message deleted."
    override val chatActionSuccess = "Saved."
    override val chatReactionPickerLabel = "React"
    override val headerProfileCd = "Profile"
    override val headerProfileMyProfile = "My Profile"
    override val headerProfileLoginCd = "Sign in"
    override val sessionReconnectingLabel = "Connecting..."
    override val sessionReconnectingRetryButton = "Retry"
    override val sessionReconnectingSignInAgainButton = "Sign in again"
    override val loginAdminSwitchLink = "For admin login, tap here"
    override val loginBackToMemberLink = "← Back to member login"
    override val sessionEndedSignedOutElsewhereMessage =
        "You were signed out because this account was logged out on another device or the session expired. Please sign in again."
    override val accountOpenByDefaultTitle = "Open by default"
    override val accountOpenByDefaultSubtitle = "Open Ajmeri Community links in this app"
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.GUJARATI -> GujaratiStrings
    AppLanguage.ENGLISH -> EnglishStrings
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { GujaratiStrings }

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
        color = colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outlineVariant),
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
fun CompactLanguageToggleButton(
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val strings = LocalAppStrings.current
    val nextLanguage = if (currentLanguage == AppLanguage.GUJARATI) {
        AppLanguage.ENGLISH
    } else {
        AppLanguage.GUJARATI
    }
    val nextShortLabel = if (nextLanguage == AppLanguage.ENGLISH) "EN" else "ગુ"
    val cdText = if (nextLanguage == AppLanguage.ENGLISH) {
        "${strings.moreMenuLanguage}: English"
    } else {
        "${strings.moreMenuLanguage}: ગુજરાતી"
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button) { onSelectLanguage(nextLanguage) }
            .semantics { contentDescription = cdText }
            .testTag("compact_language_toggle"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = colorScheme.surfaceContainerLowest,
            contentColor = colorScheme.primary,
            border = BorderStroke(1.dp, colorScheme.outlineVariant),
        ) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 34.dp, minHeight = 30.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = nextShortLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                )
            }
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
