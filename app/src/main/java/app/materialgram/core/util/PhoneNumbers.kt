package app.materialgram.core.util

import android.telephony.PhoneNumberUtils

/**
 * Сравнение телефонных номеров для поиска дублей.
 *
 * Повторяет поведение устаревшего `PhoneNumberUtils.compare(String, String)`: номера
 * считаются совпадающими, если один является окончанием другого, но не короче 7 знаков.
 * Своя реализация нужна потому, что системный метод помечен deprecated, а замена
 * `areSamePhoneNumber` доступна только с API 31 и меняет семантику (учитывает
 * национальные планы нумерации, из-за чего уже добавленный номер может перестать
 * распознаваться как дубль).
 */
object PhoneNumbers {
    fun same(a: String, b: String): Boolean {
        val left = PhoneNumberUtils.extractNetworkPortion(a) ?: return false
        val right = PhoneNumberUtils.extractNetworkPortion(b) ?: return false
        if (left.length < 7 || right.length < 7) return false
        return left.endsWith(right) || right.endsWith(left)
    }
}
