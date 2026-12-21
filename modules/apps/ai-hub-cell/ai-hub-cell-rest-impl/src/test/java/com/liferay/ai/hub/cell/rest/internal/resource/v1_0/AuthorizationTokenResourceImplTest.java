/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.ai.hub.cell.rest.internal.resource.v1_0;

import com.liferay.ai.hub.cell.authorization.AIHubCellAuthorizationTokenProvider;
import com.liferay.ai.hub.cell.rest.dto.v1_0.AuthorizationToken;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Iliyan Peychev
 */
public class AuthorizationTokenResourceImplTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_aiHubCellAuthorizationTokenProvider.
				getAuthorizationTokenJSONObject(_COMPANY_ID, _USER_ID)
		).thenReturn(
			_authorizationTokenJSONObject
		);

		Mockito.when(
			_portal.getPortalURL(_httpServletRequest)
		).thenReturn(
			_PORTAL_URL
		);

		Mockito.when(
			_aiHubCellAuthorizationTokenProvider.
				getMCPAuthorizationTokenJSONObject(
					_COMPANY_ID, _PORTAL_URL, _USER_ID)
		).thenReturn(
			_mcpAuthorizationTokenJSONObject
		);

		ReflectionTestUtil.setFieldValue(
			_authorizationTokenResourceImpl,
			"_aiHubCellAuthorizationTokenProvider",
			_aiHubCellAuthorizationTokenProvider);
		ReflectionTestUtil.setFieldValue(
			_authorizationTokenResourceImpl, "_portal", _portal);

		Company company = Mockito.mock(Company.class);

		Mockito.when(
			company.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		_authorizationTokenResourceImpl.setContextCompany(company);

		_authorizationTokenResourceImpl.setContextHttpServletRequest(
			_httpServletRequest);

		Mockito.when(
			_user.getUserId()
		).thenReturn(
			_USER_ID
		);

		_authorizationTokenResourceImpl.setContextUser(_user);
	}

	@Test
	public void testPostAuthorizationToken() throws Exception {
		_testPostAuthorizationToken(
			HttpServletRequest.BASIC_AUTH, _authorizationTokenJSONObject);
		_testPostAuthorizationToken(
			HttpServletRequest.FORM_AUTH, _mcpAuthorizationTokenJSONObject);
		_testPostAuthorizationTokenWithUnsupportedAuthType("OAuth2");
		_testPostAuthorizationTokenWithUnsupportedAuthType(
			"VulcanRequestForwarderHttpServletRequestWrapperAuthVerifier");
		_testPostAuthorizationTokenWithUnsupportedAuthType(null);
		_testPostAuthorizationTokenWithGuestUser();
	}

	private JSONObject _createAuthorizationTokenJSONObject() {
		return JSONUtil.put(
			"accessToken", RandomTestUtil.randomString()
		).put(
			"scope", RandomTestUtil.randomString()
		).put(
			"serviceURL", RandomTestUtil.randomString()
		).put(
			"userToken", RandomTestUtil.randomString()
		);
	}

	private void _testPostAuthorizationToken(
			String authType, JSONObject expectedJSONObject)
		throws Exception {

		Mockito.when(
			_httpServletRequest.getAuthType()
		).thenReturn(
			authType
		);

		AuthorizationToken authorizationToken =
			_authorizationTokenResourceImpl.postAuthorizationToken();

		Assert.assertEquals(
			expectedJSONObject.getString("accessToken"),
			authorizationToken.getAccessToken());
		Assert.assertEquals(
			expectedJSONObject.getString("scope"),
			authorizationToken.getScope());
		Assert.assertEquals(
			expectedJSONObject.getString("serviceURL"),
			authorizationToken.getServiceURL());
		Assert.assertEquals(
			expectedJSONObject.getString("userToken"),
			authorizationToken.getUserToken());
	}

	private void _testPostAuthorizationTokenWithGuestUser() throws Exception {
		Mockito.clearInvocations(_aiHubCellAuthorizationTokenProvider);

		Mockito.when(
			_httpServletRequest.getAuthType()
		).thenReturn(
			HttpServletRequest.BASIC_AUTH
		);

		Mockito.when(
			_user.isGuestUser()
		).thenReturn(
			true
		);

		Assert.assertThrows(
			PrincipalException.MustBeAuthenticated.class,
			_authorizationTokenResourceImpl::postAuthorizationToken);

		Mockito.verifyNoInteractions(_aiHubCellAuthorizationTokenProvider);
	}

	private void _testPostAuthorizationTokenWithUnsupportedAuthType(
			String authType)
		throws Exception {

		Mockito.clearInvocations(_aiHubCellAuthorizationTokenProvider);

		Mockito.when(
			_httpServletRequest.getAuthType()
		).thenReturn(
			authType
		);

		Assert.assertThrows(
			PrincipalException.class,
			_authorizationTokenResourceImpl::postAuthorizationToken);

		Mockito.verifyNoInteractions(_aiHubCellAuthorizationTokenProvider);
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _PORTAL_URL = RandomTestUtil.randomString();

	private static final long _USER_ID = RandomTestUtil.randomLong();

	private final AIHubCellAuthorizationTokenProvider
		_aiHubCellAuthorizationTokenProvider = Mockito.mock(
			AIHubCellAuthorizationTokenProvider.class);
	private final JSONObject _authorizationTokenJSONObject =
		_createAuthorizationTokenJSONObject();
	private final AuthorizationTokenResourceImpl
		_authorizationTokenResourceImpl = new AuthorizationTokenResourceImpl();
	private final HttpServletRequest _httpServletRequest = Mockito.mock(
		HttpServletRequest.class);
	private final JSONObject _mcpAuthorizationTokenJSONObject =
		_createAuthorizationTokenJSONObject();
	private final Portal _portal = Mockito.mock(Portal.class);
	private final User _user = Mockito.mock(User.class);

}