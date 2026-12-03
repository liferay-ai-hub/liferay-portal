/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {COOKIE_TYPES, checkConsent, localStorage} from 'frontend-js-web';

const DEFAULT_CHATBOT_EXTERNAL_REFERENCE_CODE = 'L_AI_HUB_DEFAULT';

const RESTORE_TIMEOUT = 300000;

function getStorageKey(chatbotExternalReferenceCode?: string): string {
	return [
		'aihub.chat',
		Liferay.ThemeDisplay.getCompanyId(),
		Liferay.ThemeDisplay.getUserId(),
		chatbotExternalReferenceCode || DEFAULT_CHATBOT_EXTERNAL_REFERENCE_CODE,
	].join('.');
}

export function getStoredChatExternalReferenceCode(
	chatbotExternalReferenceCode?: string
): string | null {
	if (!isChatStorageEnabled()) {
		return null;
	}

	const storageKey = getStorageKey(chatbotExternalReferenceCode);

	try {
		const {chatExternalReferenceCode, lastMessageSentAt} = JSON.parse(
			localStorage.getItem(
				storageKey,
				localStorage.TYPES.FUNCTIONAL
			) as string
		);

		const elapsedTime = Date.now() - lastMessageSentAt;

		if (
			chatExternalReferenceCode &&
			elapsedTime >= 0 &&
			elapsedTime < RESTORE_TIMEOUT
		) {
			return chatExternalReferenceCode;
		}
	}
	catch {}

	localStorage.removeItem(storageKey);

	return null;
}

export function isChatStorageEnabled(): boolean {

	// Only the chat's external reference code and the time its last message
	// was sent are kept, and only with consent to functional cookies

	return (
		Boolean(Liferay.FeatureFlags['LPD-114111']) &&
		checkConsent(COOKIE_TYPES.FUNCTIONAL)
	);
}

export function removeStoredChatExternalReferenceCode(
	chatbotExternalReferenceCode?: string
) {
	if (!Liferay.FeatureFlags['LPD-114111']) {
		return;
	}

	localStorage.removeItem(getStorageKey(chatbotExternalReferenceCode));
}

export function storeChatExternalReferenceCode(
	chatbotExternalReferenceCode: string | undefined,
	chatExternalReferenceCode: string
): boolean {
	return localStorage.setItem(
		getStorageKey(chatbotExternalReferenceCode),
		JSON.stringify({
			chatExternalReferenceCode,
			lastMessageSentAt: Date.now(),
		}),
		localStorage.TYPES.FUNCTIONAL
	);
}
