package com.class1c.smilecare.di

import com.class1c.smilecare.data.local.OfflineAppointmentStoreImpl
import com.class1c.smilecare.data.repository.ChatRepositoryImpl
import com.class1c.smilecare.data.repository.DentistRepositoryImpl
import com.class1c.smilecare.data.repository.AppointmentRepositoryImpl
import com.class1c.smilecare.data.repository.EquipmentRepositoryImpl
import com.class1c.smilecare.data.repository.InventoryAdvisorRepositoryImpl
import com.class1c.smilecare.data.repository.InventoryRepositoryImpl
import com.class1c.smilecare.data.repository.LuckyDrawRepositoryImpl
import com.class1c.smilecare.data.repository.PaymentRepositoryImpl
import com.class1c.smilecare.data.repository.ServiceRepositoryImpl
import com.class1c.smilecare.data.repository.StaffSecurityRepositoryImpl
import com.class1c.smilecare.data.repository.UserRepositoryImpl
import com.class1c.smilecare.domain.repository.AppointmentRepository
import com.class1c.smilecare.domain.repository.ChatRepository
import com.class1c.smilecare.domain.repository.DentistRepository
import com.class1c.smilecare.domain.repository.EquipmentRepository
import com.class1c.smilecare.domain.repository.InventoryAdvisorRepository
import com.class1c.smilecare.domain.repository.ItemRepository
import com.class1c.smilecare.domain.repository.LuckyDrawRepository
import com.class1c.smilecare.domain.repository.OfflineAppointmentStore
import com.class1c.smilecare.domain.repository.PaymentRepository
import com.class1c.smilecare.domain.repository.ServiceRepository
import com.class1c.smilecare.domain.repository.StaffSecurityRepository
import com.class1c.smilecare.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import javax.inject.Singleton

/**
 * Tells Hilt which implementation to use for each repository interface.
 *
 * `@Binds` is the compile-time, zero-boilerplate binding. `@Singleton` keeps one
 * instance for the whole app, which is what preserves the single source of truth.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindChatRepository(
        implementation: ChatRepositoryImpl,
    ): ChatRepository

    @Binds
    @Singleton
    abstract fun bindAppointmentRepository(
        implementation: AppointmentRepositoryImpl,
    ): AppointmentRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        implementation: UserRepositoryImpl
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindServiceRepository(
        implementation: ServiceRepositoryImpl
    ): ServiceRepository

    @Binds
    @Singleton
    abstract fun bindStaffSecurityRepository(
        implementation: StaffSecurityRepositoryImpl,
    ): StaffSecurityRepository

    @Binds
    @Singleton
    abstract fun bindEquipmentRepository(
        implementation: EquipmentRepositoryImpl
    ): EquipmentRepository

    @Binds
    @Singleton
    abstract fun bindItemRepository(
        implementation: InventoryRepositoryImpl
    ): ItemRepository

    @Binds
    @Singleton
    abstract fun bindInventoryAdvisorRepository(
        implementation: InventoryAdvisorRepositoryImpl
    ): InventoryAdvisorRepository

    @Binds
    @Singleton
    abstract fun bindPaymentRepository(
        implementation: PaymentRepositoryImpl
    ): PaymentRepository

    @Binds
    @Singleton
    abstract fun bindLuckyDrawRepository(
        implementation: LuckyDrawRepositoryImpl
    ): LuckyDrawRepository

    @Binds
    @Singleton
    abstract fun bindOfflineAppointmentStore(
        implementation: OfflineAppointmentStoreImpl
    ): OfflineAppointmentStore
}
