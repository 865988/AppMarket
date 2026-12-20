package top.app.market.install

import top.app.market.data.install.platform.ExternalInstallerLauncher
import top.app.market.data.install.platform.InstallConfirmationLauncher
import top.app.market.data.install.platform.InstallSessionIconProvider
import top.app.market.data.install.platform.InstallStatusIntentFactory
import top.app.market.data.install.platform.InstallTaskLauncher
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val androidInstallPlatformModule = module {
    singleOf(::InstallTaskLauncherImpl) { bind<InstallTaskLauncher>() }
    singleOf(::InstallStatusIntentFactoryImpl) { bind<InstallStatusIntentFactory>() }
    singleOf(::ExternalInstallerLauncherImpl) { bind<ExternalInstallerLauncher>() }
    singleOf(::XmsfFirewallGate)
    singleOf(::NotificationIconLoader) { bind<InstallSessionIconProvider>() }
    singleOf(::PendingInstallConfirmationStore) { bind<InstallConfirmationLauncher>() }
    singleOf(::InstallNotificationCoordinator)
}
