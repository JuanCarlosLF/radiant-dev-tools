package com.jclopez.radiant.devtools.di

import com.jclopez.radiant.devtools.adapter.scan.JsonScanResultsRepository
import com.jclopez.radiant.devtools.adapter.scan.ScanResultReader
import com.jclopez.radiant.devtools.application.scan.ScanResultsRepository
import org.koin.dsl.module
import com.jclopez.radiant.devtools.cli.configuration.ProjectPaths
import com.jclopez.radiant.devtools.adapter.items.PbsItemNamesRepository
import com.jclopez.radiant.devtools.adapter.progression.JsonProgressionNamesReader
import com.jclopez.radiant.devtools.application.items.ItemNamesRepository
import kotlin.io.path.Path

val dataModule = module {
    single<ScanResultReader> { ScanResultReader() }
    single { ProjectPaths(Path("")) }
    single<ScanResultsRepository> { JsonScanResultsRepository(get(), get<ProjectPaths>().scanResults) }
    single<ItemNamesRepository> { PbsItemNamesRepository(get<ProjectPaths>().itemNames) }
    single { JsonProgressionNamesReader(get<ProjectPaths>().progression) }
}
