package io.github.gautamcoder4019k.sharekit.di

import org.koin.core.Koin
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.mp.KoinPlatform
import org.koin.plugin.module.dsl.startKoin

@Module
@Configuration
@ComponentScan("io.github.gautamcoder4019k.sharekit")
class AppModule

@KoinApplication
class ShareKitApplication

object ShareKit {
    fun init(config: KoinAppDeclaration? = null): Koin =
        KoinPlatform.getKoinOrNull() ?: startKoin<ShareKitApplication> { config?.invoke(this) }.koin
}
