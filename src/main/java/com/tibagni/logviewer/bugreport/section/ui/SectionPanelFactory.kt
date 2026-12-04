package com.tibagni.logviewer.bugreport.section.ui

import com.tibagni.logviewer.bugreport.section.*

object SectionPanelFactory {
  fun createPanelFor(sectionName: String, section: BugReportSection): SectionPanel {
    if (section is RawDumpstateSection) return RawDumpstateSectionPanel(section)
    return when (sectionName) {
      SectionNames.BUGREPORT_INFO -> BugreportInfoSectionPanel(section as BugreportInfoSection)
      SectionNames.PLAIN_TEXT -> PlainTextBugreportPanel(section as PlainTextSection)
      SectionNames.APPLICATION_PKG -> PackageSectionPanel(section as PackagesSection)
      SectionNames.SYSTEM_HIDDEN_PKG -> PackageSectionPanel(section as PackagesSection)
      SectionNames.CARRIER_CONFIG -> CarrierConfigSectionPanel(section as CarrierConfigSection)
      SectionNames.SUBSCRIPTIONS -> SubscriptionsSectionPanel(section as SubscriptionsSection)
      SectionNames.SYSTEM_PROPERTIES -> SystemPropertiesSectionPanel(section as SystemPropertiesSection)
      SectionNames.MEMORY, SectionNames.CPU, SectionNames.KERNEL -> VitalsSectionPanel(section as VitalsSection)
      else -> object : SectionPanel("Invalid Section") {}// Should never reach here
    }
  }
}